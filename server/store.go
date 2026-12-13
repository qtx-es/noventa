package main

import (
	"encoding/json"
	"errors"
	"io/fs"
	"os"
	"path/filepath"
	"regexp"
	"sort"
	"strings"
	"sync"
	"time"
)

const (
	iterations     = 600_000
	sessionLife    = 365 * 24 * time.Hour
	trashLife      = 30 * 24 * time.Hour
	recentVersions = 50
	dailyVersions  = 180 // days
)

var photoName = regexp.MustCompile(`^\d{4}-\d{2}-\d{2}-\d{1,16}\.jpg$`)

// store keeps everything as plain files under one directory: the accounts at the
// top and what each user uploads in a folder of their own.
type store struct {
	dir string
	mu  sync.Mutex
}

// vault is the folder of one user.
type vault struct {
	dir string
	mu  *sync.Mutex
}

func openStore(dir string) (*store, error) {
	if err := os.MkdirAll(filepath.Join(dir, "users"), 0o700); err != nil {
		return nil, err
	}
	s := &store{dir: dir}
	return s, s.migrate()
}

func (s *store) path(parts ...string) string {
	return filepath.Join(append([]string{s.dir}, parts...)...)
}

// vault opens the folder of a user; id comes from users.json, never from a request.
func (s *store) vault(id string) (*vault, error) {
	v := &vault{s.path("users", id), &s.mu}
	for _, sub := range []string{"photos", "trash", "history"} {
		if err := os.MkdirAll(v.path(sub), 0o700); err != nil {
			return nil, err
		}
	}
	return v, nil
}

func (v *vault) path(parts ...string) string {
	return filepath.Join(append([]string{v.dir}, parts...)...)
}

// size is the room a user's files take.
func (s *store) size(id string) int64 {
	var total int64
	filepath.WalkDir(s.path("users", id), func(_ string, e fs.DirEntry, err error) error {
		if err == nil && !e.IsDir() {
			if info, err := e.Info(); err == nil {
				total += info.Size()
			}
		}
		return nil
	})
	return total
}

// writeFile replaces a file atomically.
func writeFile(path string, content []byte) error {
	tmp, err := os.CreateTemp(filepath.Dir(path), ".tmp-*")
	if err != nil {
		return err
	}
	defer os.Remove(tmp.Name())
	_, err = tmp.Write(content)
	if err == nil {
		err = tmp.Sync()
	}
	if closeErr := tmp.Close(); err == nil {
		err = closeErr
	}
	if err != nil {
		return err
	}
	return os.Rename(tmp.Name(), path)
}

func (s *store) readJSON(name string, into any) error {
	content, err := os.ReadFile(s.path(name))
	if err != nil {
		return err
	}
	return json.Unmarshal(content, into)
}

func (s *store) writeJSON(name string, value any) error {
	content, err := json.Marshal(value)
	if err != nil {
		return err
	}
	return writeFile(s.path(name), content)
}

// snapshot is what the app uploads: its data file plus the names it needs to be read.
type snapshot struct {
	Data    json.RawMessage `json:"data"`
	Catalog json.RawMessage `json:"catalog"`
	SavedAt string          `json:"savedAt,omitempty"`
}

func referencedPhotos(data json.RawMessage) (map[string]bool, error) {
	var parsed struct {
		Measures map[string]struct {
			Photo *string `json:"photo"`
		} `json:"measures"`
	}
	if err := json.Unmarshal(data, &parsed); err != nil {
		return nil, err
	}
	used := map[string]bool{}
	for _, m := range parsed.Measures {
		if m.Photo != nil {
			used[*m.Photo] = true
		}
	}
	return used, nil
}

// save stores a new snapshot, keeping the previous ones and the photos that
// stopped being used for a while, so that a mistake on the phone can be undone.
func (s *vault) save(snap snapshot) error {
	used, err := referencedPhotos(snap.Data)
	if err != nil {
		return err
	}
	s.mu.Lock()
	defer s.mu.Unlock()

	if old, err := os.ReadFile(s.path("data.json")); err == nil {
		name := time.Now().UTC().Format("20060102T150405.000000000") + ".json"
		if err := writeFile(s.path("history", name), old); err != nil {
			return err
		}
	} else if !errors.Is(err, fs.ErrNotExist) {
		return err
	}
	snap.SavedAt = time.Now().UTC().Format(time.RFC3339)
	content, err := json.Marshal(snap)
	if err == nil {
		err = writeFile(s.path("data.json"), content)
	}
	if err != nil {
		return err
	}
	s.pruneHistory()
	s.sweepPhotos(used)
	return nil
}

// pruneHistory keeps the latest versions plus the last one of every recent day.
func (s *vault) pruneHistory() {
	entries, err := os.ReadDir(s.path("history"))
	if err != nil {
		return
	}
	names := []string{}
	for _, e := range entries {
		if strings.HasSuffix(e.Name(), ".json") {
			names = append(names, e.Name())
		}
	}
	sort.Sort(sort.Reverse(sort.StringSlice(names)))
	oldest := time.Now().UTC().AddDate(0, 0, -dailyVersions).Format("20060102")
	days := map[string]bool{}
	for i, name := range names {
		day := name[:8]
		keep := i < recentVersions || (!days[day] && day >= oldest)
		days[day] = true
		if !keep {
			os.Remove(s.path("history", name))
		}
	}
}

func (s *vault) sweepPhotos(used map[string]bool) {
	entries, _ := os.ReadDir(s.path("photos"))
	for _, e := range entries {
		// A fresh upload may belong to a snapshot that has not arrived yet.
		info, err := e.Info()
		if err != nil || used[e.Name()] || !photoName.MatchString(e.Name()) || time.Since(info.ModTime()) < time.Hour {
			continue
		}
		now := time.Now()
		if os.Rename(s.path("photos", e.Name()), s.path("trash", e.Name())) == nil {
			os.Chtimes(s.path("trash", e.Name()), now, now)
		}
	}
	trashed, _ := os.ReadDir(s.path("trash"))
	for _, e := range trashed {
		if used[e.Name()] {
			os.Rename(s.path("trash", e.Name()), s.path("photos", e.Name()))
		} else if info, err := e.Info(); err == nil && time.Since(info.ModTime()) > trashLife {
			os.Remove(s.path("trash", e.Name()))
		}
	}
}

// reset removes every trace of the data: current, earlier versions and photos.
// The account and its picture stay.
func (s *vault) reset() error {
	s.mu.Lock()
	defer s.mu.Unlock()
	if err := os.Remove(s.path("data.json")); err != nil && !errors.Is(err, fs.ErrNotExist) {
		return err
	}
	for _, sub := range []string{"history", "photos", "trash"} {
		entries, err := os.ReadDir(s.path(sub))
		if err != nil {
			return err
		}
		for _, e := range entries {
			if err := os.Remove(s.path(sub, e.Name())); err != nil {
				return err
			}
		}
	}
	return nil
}

func (s *vault) photos() ([]string, error) {
	entries, err := os.ReadDir(s.path("photos"))
	if err != nil {
		return nil, err
	}
	names := []string{}
	for _, e := range entries {
		if photoName.MatchString(e.Name()) {
			names = append(names, e.Name())
		}
	}
	return names, nil
}
