package main

import (
	"bytes"
	"embed"
	"encoding/json"
	"errors"
	"image"
	"image/jpeg"
	_ "image/png"
	"io"
	"io/fs"
	"log"
	"net/http"
	"os"
	"strings"
	"sync"
	"time"
)

//go:embed web
var webFiles embed.FS

const (
	cookieName  = "noventa"
	maxSnapshot = 10 << 20
	maxPhoto    = 10 << 20
	maxAvatar   = 1 << 20
	avatarSide  = 512
	maxFailures = 10
	failWindow  = 15 * time.Minute
)

// limiter slows down password guessing.
type limiter struct {
	mu     sync.Mutex
	failed map[string][]time.Time
}

func (l *limiter) recent(key string) int {
	kept := l.failed[key][:0]
	for _, t := range l.failed[key] {
		if time.Since(t) < failWindow {
			kept = append(kept, t)
		}
	}
	l.failed[key] = kept
	return len(kept)
}

// attempt reserves one try for each key, counting it as failed until told
// otherwise. A key is a client or an account.
func (l *limiter) attempt(keys ...string) bool {
	l.mu.Lock()
	defer l.mu.Unlock()
	if l.recent("*") >= 10*maxFailures {
		return false
	}
	for _, key := range keys {
		if l.recent(key) >= maxFailures {
			return false
		}
	}
	now := time.Now()
	for _, key := range append(keys, "*") {
		l.failed[key] = append(l.failed[key], now)
	}
	return true
}

// release gives a try back. Earlier failures stay: getting one password right
// must not wipe the count of guesses at another.
func (l *limiter) release(keys ...string) {
	l.mu.Lock()
	defer l.mu.Unlock()
	for _, key := range append(keys, "*") {
		if n := len(l.failed[key]); n > 0 {
			l.failed[key] = l.failed[key][:n-1]
		}
	}
}

// clientAddress is the address appended by the reverse proxy.
func clientAddress(r *http.Request) string {
	forwarded := strings.Split(r.Header.Get("X-Forwarded-For"), ",")
	if last := strings.TrimSpace(forwarded[len(forwarded)-1]); last != "" {
		return last
	}
	return strings.Split(r.RemoteAddr, ":")[0]
}

func bearer(r *http.Request) string {
	token, ok := strings.CutPrefix(r.Header.Get("Authorization"), "Bearer ")
	if !ok {
		return ""
	}
	return token
}

type handler func(w http.ResponseWriter, r *http.Request, u user)

func fail(w http.ResponseWriter, err error) {
	log.Print(err)
	http.Error(w, "internal error", http.StatusInternalServerError)
}

func reply(w http.ResponseWriter, value any) {
	w.Header().Set("Content-Type", "application/json")
	json.NewEncoder(w).Encode(value)
}

func body(w http.ResponseWriter, r *http.Request, into any) bool {
	if json.NewDecoder(http.MaxBytesReader(w, r.Body, 4096)).Decode(into) != nil {
		http.Error(w, "bad request", http.StatusBadRequest)
		return false
	}
	return true
}

// refused answers the errors a person can do something about. None of them is a
// 401, which would mean that the session is gone.
func refused(w http.ResponseWriter, err error) {
	switch {
	case errors.Is(err, errBadName), errors.Is(err, errWeak):
		http.Error(w, err.Error(), http.StatusBadRequest)
	case errors.Is(err, errTaken):
		http.Error(w, err.Error(), http.StatusConflict)
	case errors.Is(err, errNoUser):
		http.Error(w, err.Error(), http.StatusNotFound)
	case errors.Is(err, errBadCode), errors.Is(err, errNeedCode):
		http.Error(w, err.Error(), http.StatusForbidden)
	default:
		fail(w, err)
	}
}

func cookieToken(r *http.Request) string {
	if c, err := r.Cookie(cookieName); err == nil {
		return c.Value
	}
	return ""
}

func newHandler(s *store) http.Handler {
	mux := http.NewServeMux()
	limit := &limiter{failed: map[string][]time.Time{}}
	// Spends the same time on a username that does not exist.
	nobody, err := newCredentials(randomHex(16))
	if err != nil {
		log.Fatal(err)
	}

	signedIn := func(cookieAllowed func(*http.Request) bool, h handler) http.HandlerFunc {
		return func(w http.ResponseWriter, r *http.Request) {
			token := bearer(r)
			if token == "" && cookieAllowed(r) {
				token = cookieToken(r)
			}
			u, ok := s.sessionUser(token)
			if !ok {
				http.Error(w, "unauthorized", http.StatusUnauthorized)
				return
			}
			w.Header().Set("Cache-Control", "private, no-store")
			h(w, r, u)
		}
	}
	// Reading works with the browser cookie or the app token.
	read := func(h handler) http.HandlerFunc {
		return signedIn(func(*http.Request) bool { return true }, h)
	}
	// Account changes from the browser also need a header of our own, which
	// another site cannot add without being allowed to.
	account := func(h handler) http.HandlerFunc {
		return signedIn(func(r *http.Request) bool { return r.Header.Get("X-Noventa") != "" }, h)
	}
	onlyRoot := func(h handler) handler {
		return func(w http.ResponseWriter, r *http.Request, u user) {
			if !u.admin() {
				http.Error(w, "forbidden", http.StatusForbidden)
				return
			}
			h(w, r, u)
		}
	}
	admin := func(h handler) http.HandlerFunc { return account(onlyRoot(h)) }
	// Diaries belong to everyone but root.
	diary := func(h func(http.ResponseWriter, *http.Request, *vault)) handler {
		return func(w http.ResponseWriter, r *http.Request, u user) {
			if u.admin() {
				http.Error(w, "root has no diary", http.StatusForbidden)
				return
			}
			v, err := s.vault(u.ID)
			if err != nil {
				fail(w, err)
				return
			}
			h(w, r, v)
		}
	}
	// Writing the diary only with the token, which a browser never sends on its own.
	write := func(h func(http.ResponseWriter, *http.Request, *vault)) http.HandlerFunc {
		return signedIn(func(*http.Request) bool { return false }, diary(h))
	}
	// confirm asks for the password again: a stolen session is not enough.
	confirm := func(w http.ResponseWriter, r *http.Request, u user, password string) bool {
		keys := []string{clientAddress(r), "user:" + u.Username}
		if !limit.attempt(keys...) {
			http.Error(w, "too many attempts", http.StatusTooManyRequests)
			return false
		}
		if !u.Password.match(password) {
			// Not 401: the session is still good.
			http.Error(w, "wrong password", http.StatusForbidden)
			return false
		}
		limit.release(keys...)
		return true
	}

	mux.HandleFunc("POST /api/login", func(w http.ResponseWriter, r *http.Request) {
		// Requiring JSON keeps other sites from posting the form for the user.
		if !strings.HasPrefix(r.Header.Get("Content-Type"), "application/json") {
			http.Error(w, "expected JSON", http.StatusUnsupportedMediaType)
			return
		}
		var in struct{ Username, Password, Code, Device string }
		if !body(w, r, &in) {
			return
		}
		client := clientAddress(r)
		keys := []string{client, "user:" + strings.ToLower(strings.TrimSpace(in.Username))}
		if !limit.attempt(keys...) {
			http.Error(w, "too many attempts", http.StatusTooManyRequests)
			return
		}
		u, found := s.userByName(in.Username)
		if !found {
			u.Password = nobody
		}
		if !u.Password.match(in.Password) || !found {
			log.Printf("failed login from %s", client)
			http.Error(w, "wrong password", http.StatusUnauthorized)
			return
		}
		if u.admin() && in.Device != "web" {
			limit.release(keys...)
			http.Error(w, "root is only for the web", http.StatusForbidden)
			return
		}
		switch err := s.secondStep(u.ID, in.Code); {
		case errors.Is(err, errNeedCode):
			limit.release(keys...)
			http.Error(w, "code needed", http.StatusPreconditionRequired)
			return
		case errors.Is(err, errBadCode):
			log.Printf("wrong code from %s", client)
			http.Error(w, "wrong code", http.StatusUnauthorized)
			return
		case err != nil:
			fail(w, err)
			return
		}
		limit.release(keys...)
		token, err := s.newSession(u.ID, in.Device)
		if err != nil {
			fail(w, err)
			return
		}
		if in.Device == "web" {
			http.SetCookie(w, &http.Cookie{
				Name: cookieName, Value: token, Path: "/", MaxAge: 30 * 24 * 3600,
				HttpOnly: true, Secure: true, SameSite: http.SameSiteStrictMode,
			})
			w.WriteHeader(http.StatusNoContent)
			return
		}
		reply(w, map[string]string{"token": token})
	})

	mux.HandleFunc("POST /api/logout", func(w http.ResponseWriter, r *http.Request) {
		token := bearer(r)
		if token == "" {
			token = cookieToken(r)
		}
		if _, ok := s.sessionUser(token); ok {
			if err := s.endSession(token); err != nil {
				fail(w, err)
				return
			}
		}
		http.SetCookie(w, &http.Cookie{Name: cookieName, Path: "/", MaxAge: -1, HttpOnly: true, Secure: true})
		w.WriteHeader(http.StatusNoContent)
	})

	// ---------- one's own account ----------

	mux.HandleFunc("GET /api/me", read(func(w http.ResponseWriter, r *http.Request, u user) {
		reply(w, map[string]any{
			"id": u.ID, "username": u.Username, "name": u.Name, "admin": u.admin(),
			"avatar": u.Avatar, "twoFactor": u.Secret != "", "recoveryLeft": len(u.Recovery),
		})
	}))

	mux.HandleFunc("PUT /api/me", account(func(w http.ResponseWriter, r *http.Request, u user) {
		var in struct{ Name string }
		if !body(w, r, &in) {
			return
		}
		err := s.update(u.ID, func(u *user) error {
			u.Name = cleanName(in.Name, u.Username)
			return nil
		})
		if err != nil {
			refused(w, err)
			return
		}
		w.WriteHeader(http.StatusNoContent)
	}))

	mux.HandleFunc("POST /api/me/password", account(func(w http.ResponseWriter, r *http.Request, u user) {
		var in struct{ Current, New string }
		if !body(w, r, &in) || !confirm(w, r, u, in.Current) {
			return
		}
		keep := bearer(r)
		if keep == "" {
			keep = cookieToken(r)
		}
		if err := s.setPassword(u.ID, in.New, keep, false); err != nil {
			refused(w, err)
			return
		}
		w.WriteHeader(http.StatusNoContent)
	}))

	mux.HandleFunc("POST /api/me/2fa/start", account(func(w http.ResponseWriter, r *http.Request, u user) {
		var in struct{ Password string }
		if !body(w, r, &in) || !confirm(w, r, u, in.Password) {
			return
		}
		if u.Secret != "" {
			http.Error(w, "already on", http.StatusConflict)
			return
		}
		secret := newTOTPSecret()
		uri := totpURI(secret, u.Username)
		qr, err := qrCode(uri)
		if err == nil {
			err = s.update(u.ID, func(u *user) error {
				u.Pending = secret
				return nil
			})
		}
		if err != nil {
			fail(w, err)
			return
		}
		reply(w, map[string]any{"secret": secret, "uri": uri, "qr": qr})
	}))

	mux.HandleFunc("POST /api/me/2fa/enable", account(func(w http.ResponseWriter, r *http.Request, u user) {
		var in struct{ Code string }
		if !body(w, r, &in) {
			return
		}
		codes, err := s.confirmSecondStep(u.ID, in.Code)
		if err != nil {
			refused(w, err)
			return
		}
		reply(w, map[string]any{"recovery": codes})
	}))

	mux.HandleFunc("POST /api/me/2fa/disable", account(func(w http.ResponseWriter, r *http.Request, u user) {
		var in struct{ Password, Code string }
		if !body(w, r, &in) || !confirm(w, r, u, in.Password) {
			return
		}
		keys := []string{clientAddress(r), "user:" + u.Username}
		if !limit.attempt(keys...) {
			http.Error(w, "too many attempts", http.StatusTooManyRequests)
			return
		}
		if err := s.secondStep(u.ID, in.Code); err != nil {
			refused(w, err)
			return
		}
		limit.release(keys...)
		err := s.update(u.ID, func(u *user) error {
			u.Secret, u.Pending, u.Recovery, u.LastStep = "", "", nil, 0
			return nil
		})
		if err != nil {
			refused(w, err)
			return
		}
		w.WriteHeader(http.StatusNoContent)
	}))

	// The picture is decoded and written again, so only pixels are stored.
	mux.HandleFunc("PUT /api/me/avatar", account(func(w http.ResponseWriter, r *http.Request, u user) {
		content, err := io.ReadAll(http.MaxBytesReader(w, r.Body, maxAvatar))
		var picture image.Image
		if err == nil {
			var config image.Config
			config, _, err = image.DecodeConfig(bytes.NewReader(content))
			if err == nil && (config.Width > avatarSide || config.Height > avatarSide) {
				err = errors.New("too big")
			}
		}
		if err == nil {
			picture, _, err = image.Decode(bytes.NewReader(content))
		}
		var out bytes.Buffer
		if err == nil {
			err = jpeg.Encode(&out, picture, &jpeg.Options{Quality: 85})
		}
		if err != nil {
			http.Error(w, "bad picture", http.StatusBadRequest)
			return
		}
		v, err := s.vault(u.ID)
		if err == nil {
			err = writeFile(v.path("avatar.jpg"), out.Bytes())
		}
		if err == nil {
			err = s.update(u.ID, func(u *user) error {
				u.Avatar = time.Now().UnixMilli()
				return nil
			})
		}
		if err != nil {
			fail(w, err)
			return
		}
		w.WriteHeader(http.StatusNoContent)
	}))

	mux.HandleFunc("DELETE /api/me/avatar", account(func(w http.ResponseWriter, r *http.Request, u user) {
		err := s.update(u.ID, func(u *user) error {
			u.Avatar = 0
			return nil
		})
		if err != nil {
			refused(w, err)
			return
		}
		os.Remove(s.path("users", u.ID, "avatar.jpg"))
		w.WriteHeader(http.StatusNoContent)
	}))

	// Everyone sees their own picture, root everyone's.
	mux.HandleFunc("GET /api/avatar/{id}", read(func(w http.ResponseWriter, r *http.Request, u user) {
		other, ok := s.userByID(r.PathValue("id"))
		if !ok || other.Avatar == 0 || other.ID != u.ID && !u.admin() {
			http.NotFound(w, r)
			return
		}
		w.Header().Set("Content-Type", "image/jpeg")
		http.ServeFile(w, r, s.path("users", other.ID, "avatar.jpg"))
	}))

	// ---------- root ----------

	mux.HandleFunc("GET /api/admin", read(onlyRoot(func(w http.ResponseWriter, r *http.Request, _ user) {
		s.mu.Lock()
		all, err := s.users()
		s.mu.Unlock()
		if err != nil {
			fail(w, err)
			return
		}
		list := []map[string]any{}
		for _, u := range all {
			if !u.admin() {
				list = append(list, map[string]any{
					"id": u.ID, "username": u.Username, "name": u.Name, "avatar": u.Avatar,
					"twoFactor": u.Secret != "", "bytes": s.size(u.ID),
				})
			}
		}
		server := map[string]any{}
		if info, err := os.Stat(s.path("noventa.apk")); err == nil {
			server["apkBytes"], server["apkDate"] = info.Size(), info.ModTime().UTC().Format(time.RFC3339)
		}
		reply(w, map[string]any{"users": list, "server": server})
	})))

	mux.HandleFunc("POST /api/admin/users", admin(func(w http.ResponseWriter, r *http.Request, _ user) {
		var in struct{ Username, Name, Password string }
		if !body(w, r, &in) {
			return
		}
		u, err := s.addUser(in.Username, in.Name, in.Password)
		if err != nil {
			refused(w, err)
			return
		}
		log.Printf("user %s created", u.Username)
		w.WriteHeader(http.StatusNoContent)
	}))

	mux.HandleFunc("POST /api/admin/users/{id}/password", admin(func(w http.ResponseWriter, r *http.Request, _ user) {
		var in struct {
			Password   string
			Disable2FA bool `json:"disable2fa"`
		}
		if !body(w, r, &in) {
			return
		}
		u, ok := s.userByID(r.PathValue("id"))
		if !ok || u.admin() {
			// Root changes its own password like everyone else, giving the current one.
			refused(w, errNoUser)
			return
		}
		if err := s.setPassword(u.ID, in.Password, "", in.Disable2FA); err != nil {
			refused(w, err)
			return
		}
		log.Printf("password of %s reset", u.Username)
		w.WriteHeader(http.StatusNoContent)
	}))

	// There is no way back from this one, so it asks for root's password.
	mux.HandleFunc("DELETE /api/admin/users/{id}", admin(func(w http.ResponseWriter, r *http.Request, root user) {
		var in struct{ Password string }
		if !body(w, r, &in) || !confirm(w, r, root, in.Password) {
			return
		}
		u, ok := s.userByID(r.PathValue("id"))
		if !ok || u.admin() {
			refused(w, errNoUser)
			return
		}
		if err := s.removeUser(u.ID); err != nil {
			refused(w, err)
			return
		}
		log.Printf("user %s deleted", u.Username)
		w.WriteHeader(http.StatusNoContent)
	}))

	// ---------- the diary ----------

	mux.HandleFunc("GET /api/data", read(diary(func(w http.ResponseWriter, r *http.Request, v *vault) {
		content, err := os.ReadFile(v.path("data.json"))
		if errors.Is(err, fs.ErrNotExist) {
			w.WriteHeader(http.StatusNoContent)
			return
		} else if err != nil {
			fail(w, err)
			return
		}
		w.Header().Set("Content-Type", "application/json")
		w.Write(content)
	})))

	mux.HandleFunc("PUT /api/data", write(func(w http.ResponseWriter, r *http.Request, v *vault) {
		var snap snapshot
		err := json.NewDecoder(http.MaxBytesReader(w, r.Body, maxSnapshot)).Decode(&snap)
		if err != nil || !bytes.HasPrefix(snap.Data, []byte("{")) {
			http.Error(w, "bad snapshot", http.StatusBadRequest)
			return
		}
		if _, err := referencedPhotos(snap.Data); err != nil {
			http.Error(w, "bad snapshot", http.StatusBadRequest)
			return
		}
		if err := v.save(snap); err != nil {
			fail(w, err)
			return
		}
		w.WriteHeader(http.StatusNoContent)
	}))

	// Deleting everything asks for the password again.
	mux.HandleFunc("POST /api/reset", signedIn(func(*http.Request) bool { return false },
		func(w http.ResponseWriter, r *http.Request, u user) {
			var in struct{ Password string }
			if !body(w, r, &in) || !confirm(w, r, u, in.Password) {
				return
			}
			diary(func(w http.ResponseWriter, r *http.Request, v *vault) {
				if err := v.reset(); err != nil {
					fail(w, err)
					return
				}
				log.Printf("all data of %s deleted", u.Username)
				w.WriteHeader(http.StatusNoContent)
			})(w, r, u)
		}))

	mux.HandleFunc("GET /api/photos", read(diary(func(w http.ResponseWriter, r *http.Request, v *vault) {
		names, err := v.photos()
		if err != nil {
			fail(w, err)
			return
		}
		reply(w, names)
	})))

	mux.HandleFunc("GET /api/photos/{name}", read(diary(func(w http.ResponseWriter, r *http.Request, v *vault) {
		name := r.PathValue("name")
		if !photoName.MatchString(name) {
			http.NotFound(w, r)
			return
		}
		w.Header().Set("Content-Type", "image/jpeg")
		// Another account on the same browser must not get it from the cache.
		w.Header().Set("Cache-Control", "private, no-cache")
		http.ServeFile(w, r, v.path("photos", name))
	})))

	mux.HandleFunc("PUT /api/photos/{name}", write(func(w http.ResponseWriter, r *http.Request, v *vault) {
		name := r.PathValue("name")
		content, err := io.ReadAll(http.MaxBytesReader(w, r.Body, maxPhoto))
		if err != nil || !photoName.MatchString(name) || !bytes.HasPrefix(content, []byte{0xFF, 0xD8, 0xFF}) {
			http.Error(w, "bad photo", http.StatusBadRequest)
			return
		}
		if err := writeFile(v.path("photos", name), content); err != nil {
			fail(w, err)
			return
		}
		w.WriteHeader(http.StatusNoContent)
	}))

	// The Android app, for phones that open the web page. Deploying puts it there.
	mux.HandleFunc("GET /app/noventa.apk", read(func(w http.ResponseWriter, r *http.Request, _ user) {
		w.Header().Set("Content-Type", "application/vnd.android.package-archive")
		w.Header().Set("Content-Disposition", `attachment; filename="noventa.apk"`)
		http.ServeFile(w, r, s.path("noventa.apk"))
	}))

	static, err := fs.Sub(webFiles, "web")
	if err != nil {
		log.Fatal(err)
	}
	files := http.FileServerFS(static)
	mux.HandleFunc("GET /", func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Cache-Control", "no-cache")
		files.ServeHTTP(w, r)
	})

	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		h := w.Header()
		h.Set("Content-Security-Policy", "default-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'self'")
		h.Set("X-Content-Type-Options", "nosniff")
		h.Set("Referrer-Policy", "no-referrer")
		h.Set("Strict-Transport-Security", "max-age=31536000")
		h.Set("X-Robots-Tag", "noindex, nofollow")
		mux.ServeHTTP(w, r)
	})
}
