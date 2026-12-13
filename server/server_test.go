package main

import (
	"io"
	"net/http"
	"net/http/httptest"
	"os"
	"strings"
	"testing"
	"time"
)

func setup(t *testing.T) (*store, *httptest.Server) {
	s, err := openStore(t.TempDir())
	if err != nil {
		t.Fatal(err)
	}
	for _, name := range []string{rootName, "ana", "bea"} {
		if _, err := s.addUser(name, name, "correct horse battery"); err != nil {
			t.Fatal(err)
		}
	}
	server := httptest.NewServer(newHandler(s))
	t.Cleanup(server.Close)
	return s, server
}

func call(t *testing.T, server *httptest.Server, method, path, body string, headers ...string) (int, string, []*http.Cookie) {
	req, err := http.NewRequest(method, server.URL+path, strings.NewReader(body))
	if err != nil {
		t.Fatal(err)
	}
	for i := 0; i+1 < len(headers); i += 2 {
		req.Header.Set(headers[i], headers[i+1])
	}
	res, err := server.Client().Do(req)
	if err != nil {
		t.Fatal(err)
	}
	defer res.Body.Close()
	content, _ := io.ReadAll(res.Body)
	return res.StatusCode, string(content), res.Cookies()
}

const login = `{"username":"ana","password":"correct horse battery","device":"app"}`

// dir is where the files of a user are.
func dir(t *testing.T, s *store, name string) *vault {
	u, ok := s.userByName(name)
	if !ok {
		t.Fatal("no user", name)
	}
	v, err := s.vault(u.ID)
	if err != nil {
		t.Fatal(err)
	}
	return v
}

func token(t *testing.T, server *httptest.Server) string {
	code, body, _ := call(t, server, "POST", "/api/login", login, "Content-Type", "application/json")
	if code != 200 {
		t.Fatalf("login: %d %s", code, body)
	}
	return "Bearer " + strings.Split(body, `"`)[3]
}

func TestEverythingNeedsAPassword(t *testing.T) {
	_, server := setup(t)
	for _, path := range []string{"/api/data", "/api/photos", "/api/photos/2026-01-01-1.jpg"} {
		if code, _, _ := call(t, server, "GET", path, ""); code != 401 {
			t.Errorf("%s: %d", path, code)
		}
	}
	if code, _, _ := call(t, server, "PUT", "/api/data", `{"data":{}}`); code != 401 {
		t.Error("write without token", code)
	}
}

func TestBrowserCookieCannotWrite(t *testing.T) {
	_, server := setup(t)
	code, _, cookies := call(t, server, "POST", "/api/login",
		`{"username":"ana","password":"correct horse battery","device":"web"}`, "Content-Type", "application/json")
	if code != 204 || len(cookies) != 1 || !cookies[0].HttpOnly || !cookies[0].Secure {
		t.Fatal("web login", code, cookies)
	}
	cookie := cookies[0].Name + "=" + cookies[0].Value
	if code, _, _ := call(t, server, "GET", "/api/data", "", "Cookie", cookie); code != 204 {
		t.Error("read with cookie", code)
	}
	if code, _, _ := call(t, server, "PUT", "/api/data", `{"data":{}}`, "Cookie", cookie); code != 401 {
		t.Error("write with cookie", code)
	}
}

func TestSnapshotsKeepHistory(t *testing.T) {
	s, server := setup(t)
	auth := token(t, server)
	for _, body := range []string{`{"data":{"a":1},"catalog":{}}`, `{"data":{"a":2},"catalog":{}}`} {
		if code, msg, _ := call(t, server, "PUT", "/api/data", body, "Authorization", auth); code != 204 {
			t.Fatal(code, msg)
		}
	}
	_, body, _ := call(t, server, "GET", "/api/data", "", "Authorization", auth)
	if !strings.Contains(body, `"a":2`) || !strings.Contains(body, "savedAt") {
		t.Error(body)
	}
	if old, _ := os.ReadDir(dir(t, s, "ana").path("history")); len(old) != 1 {
		t.Error("history", len(old))
	}
	if code, _, _ := call(t, server, "PUT", "/api/data", `{"data":[1]}`, "Authorization", auth); code != 400 {
		t.Error("bad snapshot accepted", code)
	}
}

func TestPhotos(t *testing.T) {
	s, server := setup(t)
	auth := token(t, server)
	jpeg := "\xff\xd8\xff\xe0data"
	for path, want := range map[string]int{
		"/api/photos/2026-01-01-1.jpg":   204,
		"/api/photos/..%2Fpassword.json": 400,
		"/api/photos/evil.jpg":           400,
	} {
		if code, _, _ := call(t, server, "PUT", path, jpeg, "Authorization", auth); code != want {
			t.Error(path, code)
		}
	}
	if code, _, _ := call(t, server, "PUT", "/api/photos/2026-01-01-2.jpg", "<html>", "Authorization", auth); code != 400 {
		t.Error("not a JPEG", code)
	}
	// An unused photo goes to the trash and comes back if it is referenced again.
	past := time.Now().Add(-2 * time.Hour)
	os.Chtimes(dir(t, s, "ana").path("photos", "2026-01-01-1.jpg"), past, past)
	call(t, server, "PUT", "/api/data", `{"data":{"measures":{}}}`, "Authorization", auth)
	if _, err := os.Stat(dir(t, s, "ana").path("trash", "2026-01-01-1.jpg")); err != nil {
		t.Error("not trashed", err)
	}
	call(t, server, "PUT", "/api/data",
		`{"data":{"measures":{"2026-01-01":{"photo":"2026-01-01-1.jpg"}}}}`, "Authorization", auth)
	if _, err := os.Stat(dir(t, s, "ana").path("photos", "2026-01-01-1.jpg")); err != nil {
		t.Error("not restored", err)
	}
}

func TestGuessingIsLimited(t *testing.T) {
	_, server := setup(t)
	last := 0
	for i := 0; i <= maxFailures; i++ {
		last, _, _ = call(t, server, "POST", "/api/login", `{"username":"ana","password":"nope"}`, "Content-Type", "application/json")
	}
	if last != 429 {
		t.Error(last)
	}
}

func TestAppDownloadNeedsLogin(t *testing.T) {
	s, server := setup(t)
	if err := os.WriteFile(s.path("noventa.apk"), []byte("apk"), 0o600); err != nil {
		t.Fatal(err)
	}
	if code, _, _ := call(t, server, "GET", "/app/noventa.apk", ""); code != 401 {
		t.Error("open to anyone", code)
	}
	if code, body, _ := call(t, server, "GET", "/app/noventa.apk", "", "Authorization", token(t, server)); code != 200 || body != "apk" {
		t.Error(code, body)
	}
}

func TestResetNeedsThePasswordAndRemovesEverything(t *testing.T) {
	s, server := setup(t)
	auth := token(t, server)
	call(t, server, "PUT", "/api/photos/2026-01-01-1.jpg", "\xff\xd8\xffdata", "Authorization", auth)
	for i := 0; i < 2; i++ {
		call(t, server, "PUT", "/api/data", `{"data":{}}`, "Authorization", auth)
	}
	if code, _, _ := call(t, server, "POST", "/api/reset", `{"password":"nope"}`, "Authorization", auth); code != 403 {
		t.Fatal("wrong password", code)
	}
	if _, err := os.Stat(dir(t, s, "ana").path("data.json")); err != nil {
		t.Fatal("deleted anyway", err)
	}
	body := `{"password":"correct horse battery"}`
	if code, _, _ := call(t, server, "POST", "/api/reset", body, "Authorization", auth); code != 204 {
		t.Fatal(code)
	}
	if code, _, _ := call(t, server, "GET", "/api/data", "", "Authorization", auth); code != 204 {
		t.Error("data left", code)
	}
	for _, sub := range []string{"history", "photos", "trash"} {
		if left, _ := os.ReadDir(dir(t, s, "ana").path(sub)); len(left) != 0 {
			t.Error(sub, "not empty")
		}
	}
}
