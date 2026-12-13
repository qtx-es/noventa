package main

import (
	"image"
	"image/color"
	"image/png"
	"os"
	"os/exec"
	"path/filepath"
	"strings"
	"testing"
)

// Checked against a real decoder, where there is one.
func TestQRCodesCanBeScanned(t *testing.T) {
	zbar, err := exec.LookPath("zbarimg")
	if err != nil {
		t.Skip("zbarimg is not installed")
	}
	for length := 1; length <= 213; length += 7 {
		text := strings.Repeat("otpauth://totp/Noventa:x?secret=ABC&", 6)[:length]
		rows, err := qrCode(text)
		if err != nil {
			t.Fatal(length, err)
		}
		const scale, margin = 4, 4
		side := (len(rows) + 2*margin) * scale
		img := image.NewGray(image.Rect(0, 0, side, side))
		for y := range side {
			for x := range side {
				mx, my := x/scale-margin, y/scale-margin
				shade := color.Gray{255}
				if mx >= 0 && my >= 0 && mx < len(rows) && my < len(rows) && rows[my][mx] == '1' {
					shade = color.Gray{0}
				}
				img.Set(x, y, shade)
			}
		}
		path := filepath.Join(t.TempDir(), "qr.png")
		file, err := os.Create(path)
		if err != nil {
			t.Fatal(err)
		}
		png.Encode(file, img)
		file.Close()
		out, err := exec.Command(zbar, "-q", "--raw", "-Sdisable", "-Sqrcode.enable", path).Output()
		if got := strings.TrimSuffix(string(out), "\n"); got != text {
			t.Errorf("length %d, %d modules: read %q (%v)", length, len(rows), got, err)
		}
	}
}
