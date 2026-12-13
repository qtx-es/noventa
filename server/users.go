package main

import (
	"crypto/pbkdf2"
	"crypto/rand"
	"crypto/sha256"
	"crypto/subtle"
	"encoding/hex"
	"errors"
	"io/fs"
	"os"
	"regexp"
	"strings"
	"time"
)

// rootName is the administrator: it manages the accounts and has no diary.
const rootName = "root"

var (
	userName    = regexp.MustCompile(`^[a-z0-9][a-z0-9._-]{1,31}$`)
	errBadName  = errors.New("bad username")
	errTaken    = errors.New("username taken")
	errWeak     = errors.New("the password needs at least 10 characters")
	errNoUser   = errors.New("no such user")
	errBadCode  = errors.New("wrong code")
	errNeedCode = errors.New("code needed")
)

type credentials struct {
	Salt string `json:"salt"`
	Hash string `json:"hash"`
}

type user struct {
	ID       string      `json:"id"`
	Username string      `json:"username"`
	Name     string      `json:"name"`
	Password credentials `json:"password"`
	// Changes with every new picture, so that browsers fetch it again.
	Avatar int64 `json:"avatar,omitempty"`
	// Two-step verification is on when Secret is set; Pending is one being set up.
	Secret   string   `json:"secret,omitempty"`
	Pending  string   `json:"pending,omitempty"`
	LastStep int64    `json:"lastStep,omitempty"`
	Recovery []string `json:"recovery,omitempty"` // hashes of the single-use codes
}

func (u user) admin() bool { return u.Username == rootName }

type session struct {
	User    string    `json:"user"`
	Device  string    `json:"device"`
	Created time.Time `json:"created"`
}

func hashPassword(password string, salt []byte) ([]byte, error) {
	return pbkdf2.Key(sha256.New, password, salt, iterations, 32)
}

func newCredentials(password string) (credentials, error) {
	if len(password) < 10 {
		return credentials{}, errWeak
	}
	salt := make([]byte, 16)
	rand.Read(salt)
	hash, err := hashPassword(password, salt)
	return credentials{hex.EncodeToString(salt), hex.EncodeToString(hash)}, err
}

func (c credentials) match(password string) bool {
	salt, err1 := hex.DecodeString(c.Salt)
	want, err2 := hex.DecodeString(c.Hash)
	got, err3 := hashPassword(password, salt)
	return err1 == nil && err2 == nil && err3 == nil && subtle.ConstantTimeCompare(got, want) == 1
}

func randomHex(bytes int) string {
	raw := make([]byte, bytes)
	rand.Read(raw)
	return hex.EncodeToString(raw)
}

// Only the hash of a token or a recovery code is stored.
func digest(secret string) string {
	sum := sha256.Sum256([]byte(secret))
	return hex.EncodeToString(sum[:])
}

func (s *store) users() ([]user, error) {
	all := []user{}
	err := s.readJSON("users.json", &all)
	if errors.Is(err, fs.ErrNotExist) {
		err = nil
	}
	return all, err
}

func (s *store) find(match func(user) bool) (user, bool) {
	s.mu.Lock()
	defer s.mu.Unlock()
	all, err := s.users()
	if err != nil {
		return user{}, false
	}
	for _, u := range all {
		if match(u) {
			return u, true
		}
	}
	return user{}, false
}

func (s *store) userByName(name string) (user, bool) {
	name = strings.ToLower(strings.TrimSpace(name))
	return s.find(func(u user) bool { return u.Username == name })
}

func (s *store) userByID(id string) (user, bool) {
	return s.find(func(u user) bool { return u.ID == id })
}

// update changes one user under the lock; nothing is saved if change fails.
func (s *store) update(id string, change func(*user) error) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	all, err := s.users()
	if err != nil {
		return err
	}
	for i := range all {
		if all[i].ID == id {
			if err := change(&all[i]); err != nil {
				return err
			}
			return s.writeJSON("users.json", all)
		}
	}
	return errNoUser
}

func (s *store) addUser(username, name, password string) (user, error) {
	username = strings.ToLower(strings.TrimSpace(username))
	if !userName.MatchString(username) {
		return user{}, errBadName
	}
	c, err := newCredentials(password)
	if err != nil {
		return user{}, err
	}
	u := user{ID: randomHex(8), Username: username, Name: cleanName(name, username), Password: c}
	if username == rootName {
		u.ID = rootName
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	all, err := s.users()
	if err != nil {
		return user{}, err
	}
	for _, other := range all {
		if other.Username == username {
			return user{}, errTaken
		}
	}
	return u, s.writeJSON("users.json", append(all, u))
}

func cleanName(name, fallback string) string {
	runes := []rune(strings.TrimSpace(name))
	if len(runes) == 0 {
		return fallback
	}
	return string(runes[:min(len(runes), 60)])
}

// setPassword closes the user's sessions, except the one to keep. It can also
// switch two-step verification off, for who has lost the phone.
func (s *store) setPassword(id, password, keep string, withoutSecondStep bool) error {
	c, err := newCredentials(password)
	if err != nil {
		return err
	}
	err = s.update(id, func(u *user) error {
		u.Password = c
		if withoutSecondStep {
			u.Secret, u.Pending, u.Recovery, u.LastStep = "", "", nil, 0
		}
		return nil
	})
	if err != nil {
		return err
	}
	return s.endSessions(id, keep)
}

// removeUser deletes the account and everything it had uploaded.
func (s *store) removeUser(id string) error {
	if err := s.endSessions(id, ""); err != nil {
		return err
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	all, err := s.users()
	if err != nil {
		return err
	}
	for i, u := range all {
		if u.ID == id && !u.admin() {
			if err := os.RemoveAll(s.path("users", u.ID)); err != nil {
				return err
			}
			return s.writeJSON("users.json", append(all[:i], all[i+1:]...))
		}
	}
	return errNoUser
}

// secondStep accepts a code of the authenticator app, or a recovery code, once.
func (s *store) secondStep(id, code string) error {
	code = strings.ToLower(strings.NewReplacer(" ", "", "-", "").Replace(code))
	return s.update(id, func(u *user) error {
		if u.Secret == "" {
			return nil
		}
		if code == "" {
			return errNeedCode
		}
		if step, ok := totpStep(u.Secret, code, u.LastStep, time.Now()); ok {
			u.LastStep = step
			return nil
		}
		for i, hash := range u.Recovery {
			if hash == digest(code) {
				u.Recovery = append(u.Recovery[:i], u.Recovery[i+1:]...)
				return nil
			}
		}
		return errBadCode
	})
}

// confirmSecondStep turns two-step verification on once the app shows the right
// code, and returns the recovery codes, which are not kept.
func (s *store) confirmSecondStep(id, code string) ([]string, error) {
	var codes []string
	err := s.update(id, func(u *user) error {
		step, ok := totpStep(u.Pending, strings.ReplaceAll(code, " ", ""), 0, time.Now())
		if !ok {
			return errBadCode
		}
		u.Secret, u.Pending, u.LastStep, u.Recovery = u.Pending, "", step, nil
		for range 10 {
			c := randomHex(5)
			codes = append(codes, c)
			u.Recovery = append(u.Recovery, digest(c))
		}
		return nil
	})
	return codes, err
}

func (s *store) sessions() map[string]session {
	all := map[string]session{}
	_ = s.readJSON("sessions.json", &all)
	for id, v := range all {
		if time.Since(v.Created) > sessionLife || v.User == "" {
			delete(all, id)
		}
	}
	return all
}

func (s *store) newSession(userID, device string) (string, error) {
	token := randomHex(32)
	s.mu.Lock()
	defer s.mu.Unlock()
	all := s.sessions()
	all[digest(token)] = session{userID, device, time.Now()}
	return token, s.writeJSON("sessions.json", all)
}

// sessionUser returns who the token belongs to.
func (s *store) sessionUser(token string) (user, bool) {
	if token == "" {
		return user{}, false
	}
	s.mu.Lock()
	v, ok := s.sessions()[digest(token)]
	s.mu.Unlock()
	if !ok {
		return user{}, false
	}
	return s.userByID(v.User)
}

func (s *store) endSession(token string) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	all := s.sessions()
	delete(all, digest(token))
	return s.writeJSON("sessions.json", all)
}

func (s *store) endSessions(userID, keep string) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	all := s.sessions()
	for id, v := range all {
		if v.User == userID && (keep == "" || id != digest(keep)) {
			delete(all, id)
		}
	}
	return s.writeJSON("sessions.json", all)
}

// migrate turns the single password of the first versions into the root
// account. What had been uploaded with it becomes a normal user's, "user", with
// that same password, since root has no diary.
func (s *store) migrate() error {
	var old credentials
	if err := s.readJSON("password.json", &old); errors.Is(err, fs.ErrNotExist) {
		return nil
	} else if err != nil {
		return err
	}
	all := []user{{ID: rootName, Username: rootName, Name: rootName, Password: old}}
	if _, err := os.Stat(s.path("data.json")); err == nil {
		all = append(all, user{ID: "user", Username: "user", Name: "user", Password: old})
		if err := os.MkdirAll(s.path("users", "user"), 0o700); err != nil {
			return err
		}
		// data.json goes last: while it is there, this is done again.
		for _, name := range []string{"photos", "trash", "history", "data.json"} {
			err := os.Rename(s.path(name), s.path("users", "user", name))
			if err != nil && !errors.Is(err, fs.ErrNotExist) {
				return err
			}
		}
	}
	if err := s.writeJSON("users.json", all); err != nil {
		return err
	}
	for _, name := range []string{"photos", "trash", "history"} {
		os.Remove(s.path(name)) // only if empty
	}
	return os.Remove(s.path("password.json"))
}
