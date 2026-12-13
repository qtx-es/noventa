package main

import (
	"crypto/hmac"
	"crypto/rand"
	"crypto/sha1"
	"encoding/base32"
	"encoding/binary"
	"fmt"
	"net/url"
	"time"
)

// Time-based one-time passwords (RFC 6238) as authenticator apps expect them:
// HMAC-SHA1, six digits, a new one every thirty seconds.

const totpPeriod = 30

var totpEncoding = base32.StdEncoding.WithPadding(base32.NoPadding)

func newTOTPSecret() string {
	raw := make([]byte, 20)
	rand.Read(raw)
	return totpEncoding.EncodeToString(raw)
}

func totpCode(secret []byte, step int64) string {
	mac := hmac.New(sha1.New, secret)
	binary.Write(mac, binary.BigEndian, step)
	sum := mac.Sum(nil)
	offset := sum[len(sum)-1] & 0x0f
	value := binary.BigEndian.Uint32(sum[offset:]) & 0x7fffffff
	return fmt.Sprintf("%06d", value%1_000_000)
}

// totpStep returns the time step the code belongs to, allowing for a clock that
// is one period off. Steps up to after are refused, so that a code works once.
func totpStep(secret, code string, after int64, now time.Time) (int64, bool) {
	key, err := totpEncoding.DecodeString(secret)
	if err != nil || len(key) == 0 {
		return 0, false
	}
	current := now.Unix() / totpPeriod
	for step := current - 1; step <= current+1; step++ {
		if step > after && hmac.Equal([]byte(totpCode(key, step)), []byte(code)) {
			return step, true
		}
	}
	return 0, false
}

func totpURI(secret, username string) string {
	return "otpauth://totp/" + url.PathEscape("Noventa:"+username) +
		"?secret=" + secret + "&issuer=Noventa"
}
