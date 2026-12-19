package main

import (
	"net/http"
	"net/http/httptest"
	"testing"
)

func TestAllowOrigins(t *testing.T) {
	inner := http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) { w.WriteHeader(http.StatusOK) })
	ask := func(h http.Handler, method, origin string) *httptest.ResponseRecorder {
		r := httptest.NewRequest(method, "/api/data", nil)
		if origin != "" {
			r.Header.Set("Origin", origin)
		}
		w := httptest.NewRecorder()
		h.ServeHTTP(w, r)
		return w
	}
	on := allowOrigins(inner, "https://app.example, https://other.example/")
	if got := ask(on, "GET", "https://app.example").Header().Get("Access-Control-Allow-Origin"); got != "https://app.example" {
		t.Errorf("allowed origin got %q", got)
	}
	if got := ask(on, "GET", "https://evil.example").Header().Get("Access-Control-Allow-Origin"); got != "" {
		t.Errorf("other origin got %q", got)
	}
	pre := ask(on, "OPTIONS", "https://other.example")
	if pre.Code != http.StatusNoContent || pre.Header().Get("Access-Control-Allow-Headers") == "" {
		t.Errorf("preflight: %d %v", pre.Code, pre.Header())
	}
	if got := ask(allowOrigins(inner, ""), "GET", "https://app.example").Header().Get("Access-Control-Allow-Origin"); got != "" {
		t.Errorf("off by default, got %q", got)
	}
}
