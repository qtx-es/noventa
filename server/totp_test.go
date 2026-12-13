package main

import (
	"testing"
	"time"
)

// The SHA-1 vectors of RFC 6238, cut to six digits.
func TestTOTPMatchesTheStandard(t *testing.T) {
	key := []byte("12345678901234567890")
	for at, want := range map[int64]string{59: "287082", 1111111109: "081804", 2000000000: "279037"} {
		if got := totpCode(key, at/totpPeriod); got != want {
			t.Error(at, got, want)
		}
	}
	secret := totpEncoding.EncodeToString(key)
	now := time.Unix(59, 0)
	step, ok := totpStep(secret, "287082", 0, now)
	if !ok || step != 1 {
		t.Fatal("refused", step, ok)
	}
	if _, ok := totpStep(secret, "287082", step, now); ok {
		t.Error("the same code worked twice")
	}
}
