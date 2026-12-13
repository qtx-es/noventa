package main

import (
	"bytes"
	"encoding/json"
	"image"
	"image/png"
	"net/http/httptest"
	"os"
	"strings"
	"testing"
	"time"
)

// web signs in like the dashboard and returns the headers it would send.
func web(t *testing.T, server *httptest.Server, name string) []string {
	code, body, cookies := call(t, server, "POST", "/api/login",
		`{"username":"`+name+`","password":"correct horse battery","device":"web"}`, "Content-Type", "application/json")
	if code != 204 || len(cookies) != 1 {
		t.Fatal("login", name, code, body)
	}
	return []string{"Cookie", cookies[0].Name + "=" + cookies[0].Value, "X-Noventa", "1"}
}

func expect(t *testing.T, server *httptest.Server, want int, method, path, body string, headers ...string) string {
	t.Helper()
	code, out, _ := call(t, server, method, path, body, headers...)
	if code != want {
		t.Fatalf("%s %s: %d %s, want %d", method, path, code, out, want)
	}
	return out
}

func TestEveryoneHasTheirOwnDiary(t *testing.T) {
	_, server := setup(t)
	ana := token(t, server)
	expect(t, server, 204, "PUT", "/api/data", `{"data":{"who":"ana"}}`, "Authorization", ana)
	expect(t, server, 204, "PUT", "/api/photos/2026-01-01-1.jpg", "\xff\xd8\xffana", "Authorization", ana)
	bea := web(t, server, "bea")
	expect(t, server, 204, "GET", "/api/data", "", bea...)
	expect(t, server, 404, "GET", "/api/photos/2026-01-01-1.jpg", "", bea...)
}

func TestRootOnlyManages(t *testing.T) {
	_, server := setup(t)
	expect(t, server, 403, "POST", "/api/login",
		`{"username":"root","password":"correct horse battery","device":"app"}`, "Content-Type", "application/json")
	root := web(t, server, "root")
	expect(t, server, 403, "GET", "/api/data", "", root...)
	ana := web(t, server, "ana")
	expect(t, server, 403, "GET", "/api/admin", "", ana...)
	expect(t, server, 403, "POST", "/api/admin/users", `{"username":"eve","password":"0123456789"}`, ana...)

	expect(t, server, 204, "POST", "/api/admin/users", `{"username":"Carl","name":"Carl C","password":"0123456789"}`, root...)
	expect(t, server, 409, "POST", "/api/admin/users", `{"username":"carl","password":"0123456789"}`, root...)
	expect(t, server, 400, "POST", "/api/admin/users", `{"username":"../x","password":"0123456789"}`, root...)
	expect(t, server, 400, "POST", "/api/admin/users", `{"username":"dan","password":"short"}`, root...)
	list := expect(t, server, 200, "GET", "/api/admin", "", root...)
	if !strings.Contains(list, `"username":"carl"`) || strings.Contains(list, "hash") || strings.Contains(list, `"username":"root"`) {
		t.Error(list)
	}
	// Reading needs only the cookie, as the browser asks for it.
	expect(t, server, 200, "GET", "/api/admin", "", root[:2]...)
	// Without our header a cookie cannot change anything.
	expect(t, server, 401, "POST", "/api/admin/users", `{"username":"eve","password":"0123456789"}`, root[:2]...)
}

func TestRootDeletesUsersWithTheirData(t *testing.T) {
	s, server := setup(t)
	ana := token(t, server)
	expect(t, server, 204, "PUT", "/api/data", `{"data":{}}`, "Authorization", ana)
	u, _ := s.userByName("ana")
	root := web(t, server, "root")
	mine := `{"password":"correct horse battery"}`
	expect(t, server, 403, "DELETE", "/api/admin/users/"+u.ID, mine, web(t, server, "bea")...)
	expect(t, server, 403, "DELETE", "/api/admin/users/"+u.ID, `{"password":"nope"}`, root...)
	expect(t, server, 404, "DELETE", "/api/admin/users/root", mine, root...)
	if _, ok := s.userByName("ana"); !ok {
		t.Fatal("deleted too soon")
	}
	expect(t, server, 204, "DELETE", "/api/admin/users/"+u.ID, mine, root...)
	expect(t, server, 401, "GET", "/api/data", "", "Authorization", ana)
	if _, err := os.Stat(s.path("users", u.ID)); !os.IsNotExist(err) {
		t.Error("files left", err)
	}
	for _, name := range []string{"root", "bea"} {
		if _, ok := s.userByName(name); !ok {
			t.Error(name, "gone too")
		}
	}
}

func TestResettingAPasswordClosesTheSessions(t *testing.T) {
	s, server := setup(t)
	ana := token(t, server)
	u, _ := s.userByName("ana")
	expect(t, server, 204, "POST", "/api/admin/users/"+u.ID+"/password", `{"password":"another password"}`, web(t, server, "root")...)
	expect(t, server, 401, "GET", "/api/data", "", "Authorization", ana)
	expect(t, server, 404, "POST", "/api/admin/users/root/password", `{"password":"another password"}`, web(t, server, "root")...)
}

func TestChangingOnesPasswordKeepsThisSession(t *testing.T) {
	_, server := setup(t)
	phone := token(t, server)
	browser := web(t, server, "ana")
	expect(t, server, 403, "POST", "/api/me/password", `{"current":"nope","new":"another password"}`, browser...)
	expect(t, server, 204, "POST", "/api/me/password", `{"current":"correct horse battery","new":"another password"}`, browser...)
	expect(t, server, 200, "GET", "/api/me", "", browser...)
	expect(t, server, 401, "GET", "/api/me", "", "Authorization", phone)
}

func TestTwoStepVerification(t *testing.T) {
	s, server := setup(t)
	browser := web(t, server, "ana")
	var started struct {
		Secret string
		QR     []string `json:"qr"`
	}
	json.Unmarshal([]byte(expect(t, server, 200, "POST", "/api/me/2fa/start", `{"password":"correct horse battery"}`, browser...)), &started)
	if started.Secret == "" || len(started.QR) < 21 {
		t.Fatal(started)
	}
	expect(t, server, 403, "POST", "/api/me/2fa/enable", `{"code":"000000x"}`, browser...)
	key, _ := totpEncoding.DecodeString(started.Secret)
	step := time.Now().Unix() / totpPeriod
	var enabled struct{ Recovery []string }
	json.Unmarshal([]byte(expect(t, server, 200, "POST", "/api/me/2fa/enable", `{"code":"`+totpCode(key, step-1)+`"}`, browser...)), &enabled)
	if len(enabled.Recovery) != 10 {
		t.Fatal(enabled)
	}

	signIn := func(want int, code string) {
		t.Helper()
		expect(t, server, want, "POST", "/api/login",
			`{"username":"ana","password":"correct horse battery","device":"app","code":"`+code+`"}`, "Content-Type", "application/json")
	}
	signIn(428, "")
	signIn(401, "wrong")
	signIn(200, totpCode(key, step))
	signIn(401, totpCode(key, step)) // once only
	signIn(200, enabled.Recovery[0])
	signIn(401, enabled.Recovery[0])

	// Root can switch it off for who has lost the phone.
	u, _ := s.userByName("ana")
	expect(t, server, 204, "POST", "/api/admin/users/"+u.ID+"/password",
		`{"password":"correct horse battery","disable2fa":true}`, web(t, server, "root")...)
	signIn(200, "")
}

func TestProfileAndAvatar(t *testing.T) {
	s, server := setup(t)
	browser := web(t, server, "ana")
	expect(t, server, 204, "PUT", "/api/me", `{"name":"  Ana A  "}`, browser...)
	var picture bytes.Buffer
	png.Encode(&picture, image.NewRGBA(image.Rect(0, 0, 8, 8)))
	expect(t, server, 204, "PUT", "/api/me/avatar", picture.String(), browser...)
	expect(t, server, 400, "PUT", "/api/me/avatar", "<svg/>", browser...)
	var huge bytes.Buffer
	png.Encode(&huge, image.NewRGBA(image.Rect(0, 0, 600, 8)))
	expect(t, server, 400, "PUT", "/api/me/avatar", huge.String(), browser...)

	u, _ := s.userByName("ana")
	if me := expect(t, server, 200, "GET", "/api/me", "", browser...); !strings.Contains(me, `"name":"Ana A"`) {
		t.Error(me)
	}
	if got := expect(t, server, 200, "GET", "/api/avatar/"+u.ID, "", browser...); !strings.HasPrefix(got, "\xff\xd8\xff") {
		t.Error("not a JPEG")
	}
	expect(t, server, 404, "GET", "/api/avatar/"+u.ID, "", web(t, server, "bea")...)
	expect(t, server, 200, "GET", "/api/avatar/"+u.ID, "", web(t, server, "root")...)
}

func TestGuessingOneAccountIsNotResetByAnother(t *testing.T) {
	_, server := setup(t)
	last := 0
	for i := 0; i <= maxFailures; i++ {
		last, _, _ = call(t, server, "POST", "/api/login", `{"username":"bea","password":"nope"}`, "Content-Type", "application/json")
		if i < maxFailures-1 {
			token(t, server) // a good login of one's own in between
		}
	}
	if last != 429 {
		t.Error(last)
	}
}

func TestTheOldSinglePasswordBecomesRoot(t *testing.T) {
	for _, withData := range []bool{false, true} {
		dir := t.TempDir()
		c, err := newCredentials("correct horse battery")
		if err != nil {
			t.Fatal(err)
		}
		old := &store{dir: dir}
		old.writeJSON("password.json", c)
		os.Mkdir(old.path("photos"), 0o700)
		if withData {
			os.WriteFile(old.path("data.json"), []byte(`{"data":{}}`), 0o600)
			os.WriteFile(old.path("photos", "2026-01-01-1.jpg"), []byte("x"), 0o600)
		}
		s, err := openStore(dir)
		if err != nil {
			t.Fatal(err)
		}
		if root, ok := s.userByName("root"); !ok || !root.Password.match("correct horse battery") {
			t.Fatal("no root")
		}
		if _, ok := s.userByName("user"); ok != withData {
			t.Fatal("user", ok)
		}
		if withData {
			if _, err := os.Stat(s.path("users", "user", "photos", "2026-01-01-1.jpg")); err != nil {
				t.Error(err)
			}
		}
		if _, err := os.Stat(s.path("password.json")); err == nil {
			t.Error("password.json left behind")
		}
	}
}
