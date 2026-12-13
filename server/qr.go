package main

import (
	"errors"
	"strings"
)

// A small QR code encoder (ISO/IEC 18004), only as much as the two-step
// verification link needs: byte mode, error correction level M, versions 1-10.

// Error correction codewords per block, then the data codewords of every block.
var qrBlocks = [11]struct {
	ecc  int
	data []int
}{
	1: {10, []int{16}}, 2: {16, []int{28}}, 3: {26, []int{44}}, 4: {18, []int{32, 32}},
	5: {24, []int{43, 43}}, 6: {16, []int{27, 27, 27, 27}}, 7: {18, []int{31, 31, 31, 31}},
	8: {22, []int{38, 38, 39, 39}}, 9: {22, []int{36, 36, 36, 37, 37}},
	10: {26, []int{43, 43, 43, 43, 44}},
}

var qrAlignment = [11][]int{
	2: {6, 18}, 3: {6, 22}, 4: {6, 26}, 5: {6, 30}, 6: {6, 34},
	7: {6, 22, 38}, 8: {6, 24, 42}, 9: {6, 26, 46}, 10: {6, 28, 50},
}

// gfMul multiplies in GF(256) modulo x^8+x^4+x^3+x^2+1.
func gfMul(a, b byte) byte {
	var product byte
	for i := 7; i >= 0; i-- {
		carry := product >> 7
		product <<= 1
		if carry != 0 {
			product ^= 0x1d
		}
		if b>>i&1 != 0 {
			product ^= a
		}
	}
	return product
}

// reedSolomon returns the error correction codewords of a block.
func reedSolomon(data []byte, degree int) []byte {
	// The generator is the product of (x - 2^i).
	generator := make([]byte, degree)
	generator[degree-1] = 1
	root := byte(1)
	for range degree {
		for j := range generator {
			generator[j] = gfMul(generator[j], root)
			if j+1 < degree {
				generator[j] ^= generator[j+1]
			}
		}
		root = gfMul(root, 2)
	}
	rest := make([]byte, degree)
	for _, b := range data {
		factor := b ^ rest[0]
		copy(rest, rest[1:])
		rest[degree-1] = 0
		for i := range rest {
			rest[i] ^= gfMul(generator[i], factor)
		}
	}
	return rest
}

// codewords packs the text and interleaves the blocks with their correction.
func codewords(text string, version int) []byte {
	spec := qrBlocks[version]
	capacity := 0
	for _, n := range spec.data {
		capacity += n
	}
	var bits []bool
	put := func(value, length int) {
		for i := length - 1; i >= 0; i-- {
			bits = append(bits, value>>i&1 != 0)
		}
	}
	put(0b0100, 4) // byte mode
	if version < 10 {
		put(len(text), 8)
	} else {
		put(len(text), 16)
	}
	for _, b := range []byte(text) {
		put(int(b), 8)
	}
	put(0, min(4, capacity*8-len(bits)))
	for len(bits)%8 != 0 {
		put(0, 1)
	}
	for pad := 0; len(bits) < capacity*8; pad++ {
		put([]int{0xec, 0x11}[pad%2], 8)
	}
	data := make([]byte, capacity)
	for i, bit := range bits {
		if bit {
			data[i/8] |= 1 << (7 - i%8)
		}
	}

	var blocks, corrections [][]byte
	for _, n := range spec.data {
		blocks = append(blocks, data[:n])
		corrections = append(corrections, reedSolomon(data[:n], spec.ecc))
		data = data[n:]
	}
	var out []byte
	for i := range spec.data[len(spec.data)-1] {
		for _, block := range blocks {
			if i < len(block) {
				out = append(out, block[i])
			}
		}
	}
	for i := range spec.ecc {
		for _, correction := range corrections {
			out = append(out, correction[i])
		}
	}
	return out
}

type qrGrid struct {
	size           int
	dark, function []bool
}

func (g *qrGrid) set(x, y int, dark bool) {
	g.dark[y*g.size+x] = dark
	g.function[y*g.size+x] = true
}

// bch appends the check bits of the format and version fields.
func bch(value, generator, length int) int {
	rest := value
	for range length {
		rest = rest<<1 ^ (rest>>(length-1))*generator
	}
	return value<<length | rest
}

// drawFormat writes the two copies of the level and mask; M is encoded as zero.
func (g *qrGrid) drawFormat(mask int) {
	bits := bch(mask, 0x537, 10) ^ 0x5412
	bit := func(i int) bool { return bits>>i&1 != 0 }
	for i := range 6 {
		g.set(8, i, bit(i))
	}
	g.set(8, 7, bit(6))
	g.set(8, 8, bit(7))
	g.set(7, 8, bit(8))
	for i := 9; i < 15; i++ {
		g.set(14-i, 8, bit(i))
	}
	for i := range 8 {
		g.set(g.size-1-i, 8, bit(i))
	}
	for i := 8; i < 15; i++ {
		g.set(8, g.size-15+i, bit(i))
	}
	g.set(8, g.size-8, true)
}

func newGrid(version int) *qrGrid {
	size := 17 + 4*version
	g := &qrGrid{size, make([]bool, size*size), make([]bool, size*size)}
	for i := range size {
		g.set(6, i, i%2 == 0)
		g.set(i, 6, i%2 == 0)
	}
	// The three big corner squares, with their light border.
	for _, c := range [][2]int{{3, 3}, {size - 4, 3}, {3, size - 4}} {
		for dy := -4; dy <= 4; dy++ {
			for dx := -4; dx <= 4; dx++ {
				x, y := c[0]+dx, c[1]+dy
				if x >= 0 && x < size && y >= 0 && y < size {
					d := max(abs(dx), abs(dy))
					g.set(x, y, d != 2 && d != 4)
				}
			}
		}
	}
	at := qrAlignment[version]
	for i, cx := range at {
		for j, cy := range at {
			last := len(at) - 1
			if i == 0 && j == 0 || i == 0 && j == last || i == last && j == 0 {
				continue
			}
			for dy := -2; dy <= 2; dy++ {
				for dx := -2; dx <= 2; dx++ {
					g.set(cx+dx, cy+dy, max(abs(dx), abs(dy)) != 1)
				}
			}
		}
	}
	g.drawFormat(0)
	if version >= 7 {
		bits := bch(version, 0x1f25, 12)
		for i := range 18 {
			a, b := size-11+i%3, i/3
			g.set(a, b, bits>>i&1 != 0)
			g.set(b, a, bits>>i&1 != 0)
		}
	}
	return g
}

func abs(n int) int { return max(n, -n) }

// place fills the free modules in the zigzag the standard prescribes.
func (g *qrGrid) place(data []byte) {
	i := 0
	for right := g.size - 1; right >= 1; right -= 2 {
		if right == 6 {
			right = 5
		}
		for step := range g.size {
			for j := range 2 {
				x, y := right-j, step
				if (right+1)&2 == 0 {
					y = g.size - 1 - step
				}
				if !g.function[y*g.size+x] && i < len(data)*8 {
					g.dark[y*g.size+x] = data[i/8]>>(7-i%8)&1 != 0
					i++
				}
			}
		}
	}
}

func (g *qrGrid) applyMask(mask int) {
	for y := range g.size {
		for x := range g.size {
			var invert bool
			switch mask {
			case 0:
				invert = (x+y)%2 == 0
			case 1:
				invert = y%2 == 0
			case 2:
				invert = x%3 == 0
			case 3:
				invert = (x+y)%3 == 0
			case 4:
				invert = (x/3+y/2)%2 == 0
			case 5:
				invert = x*y%2+x*y%3 == 0
			case 6:
				invert = (x*y%2+x*y%3)%2 == 0
			case 7:
				invert = ((x+y)%2+x*y%3)%2 == 0
			}
			if invert && !g.function[y*g.size+x] {
				g.dark[y*g.size+x] = !g.dark[y*g.size+x]
			}
		}
	}
}

func (g *qrGrid) rows() []string {
	rows := make([]string, g.size)
	for y := range g.size {
		var row strings.Builder
		for x := range g.size {
			if g.dark[y*g.size+x] {
				row.WriteByte('1')
			} else {
				row.WriteByte('0')
			}
		}
		rows[y] = row.String()
	}
	return rows
}

// penalty scores how hard a symbol is to scan; the lowest mask wins.
func penalty(rows []string) int {
	size := len(rows)
	lines := append([]string{}, rows...)
	for x := range size {
		column := make([]byte, size)
		for y := range size {
			column[y] = rows[y][x]
		}
		lines = append(lines, string(column))
	}
	score, dark := 0, 0
	for i, line := range lines {
		run := 0
		for j := range line {
			if j > 0 && line[j] == line[j-1] {
				run++
			} else {
				run = 1
			}
			if run == 5 {
				score += 3
			} else if run > 5 {
				score++
			}
			if i < size && line[j] == '1' {
				dark++
			}
		}
		score += 40 * (strings.Count(line, "10111010000") + strings.Count(line, "00001011101"))
	}
	for y := range size - 1 {
		for x := range size - 1 {
			if c := rows[y][x]; rows[y][x+1] == c && rows[y+1][x] == c && rows[y+1][x+1] == c {
				score += 3
			}
		}
	}
	return score + 10*(abs(dark*20-size*size*10)/(size*size))
}

// qrCode returns the symbol as one string per row, '1' for the dark modules.
func qrCode(text string) ([]string, error) {
	for version := 1; version <= 10; version++ {
		capacity := 0
		for _, n := range qrBlocks[version].data {
			capacity += n
		}
		header := 2
		if version == 10 {
			header = 3
		}
		if len(text)+header > capacity {
			continue
		}
		g := newGrid(version)
		g.place(codewords(text, version))
		var best []string
		lowest := 0
		for mask := range 8 {
			g.drawFormat(mask)
			g.applyMask(mask)
			rows := g.rows()
			if score := penalty(rows); best == nil || score < lowest {
				best, lowest = rows, score
			}
			g.applyMask(mask) // applying it twice undoes it
		}
		return best, nil
	}
	return nil, errors.New("too long for a QR code")
}
