package main

import (
	"os"
	"os/exec"
	"path/filepath"
	"reflect"
	"strings"
	"testing"
)

func TestWindowsLauncher(t *testing.T) {
	dir := filepath.Join(t.TempDir(), "My Scans", "印刷")
	cmd := command(filepath.Join(dir, "LeafLace.exe"), "windows")
	want := []string{filepath.Join(dir, "runtime/bin/javaw.exe"), "-jar", filepath.Join(dir, "LeafLace.jar")}
	if !reflect.DeepEqual(cmd.Args, want) {
		t.Fatalf("command = %q, want %q", cmd.Args, want)
	}
}

func TestMacLauncher(t *testing.T) {
	dir := filepath.Join(t.TempDir(), "本日の資料", "LeafLace.app/Contents/MacOS")
	cmd := command(filepath.Join(dir, "LeafLace"), "darwin")
	want := []string{filepath.Join(dir, "runtime/Contents/Home/bin/java"), "-Dapple.awt.application.name=LeafLace", "-jar", filepath.Join(dir, "LeafLace.jar")}
	if !reflect.DeepEqual(cmd.Args, want) {
		t.Fatalf("command = %q, want %q", cmd.Args, want)
	}
}

func TestBundleIdentity(t *testing.T) {
	data, err := os.ReadFile("../macos/Info.plist")
	if err != nil {
		t.Fatal(err)
	}
	for key, value := range map[string]string{
		"CFBundleIdentifier": "com.xinlym.leaflace", "CFBundleName": "LeafLace",
		"CFBundleExecutable": "LeafLace", "CFBundlePackageType": "APPL",
		"CFBundleShortVersionString": "1.0.0", "CFBundleVersion": "1",
	} {
		if !strings.Contains(string(data), "<key>"+key+"</key><string>"+value+"</string>") {
			t.Errorf("bad or missing %s", key)
		}
	}
}

func TestResourceLinks(t *testing.T) {
	app := filepath.Join(t.TempDir(), "Proofs with spaces", "LeafLace.app")
	contents := filepath.Join(app, "Contents")
	java := filepath.Join(contents, "Resources/runtime/Contents/Home/bin/java")
	if err := os.MkdirAll(filepath.Dir(java), 0755); err != nil {
		t.Fatal(err)
	}
	if err := os.MkdirAll(filepath.Join(contents, "MacOS"), 0755); err != nil {
		t.Fatal(err)
	}
	jar := filepath.Join(contents, "Resources/LeafLace.jar")
	for _, path := range []string{java, jar} {
		if err := os.WriteFile(path, []byte("test"), 0755); err != nil {
			t.Fatal(err)
		}
	}
	if out, err := exec.Command("sh", "../macos/link-resources.sh", app).CombinedOutput(); err != nil {
		t.Fatalf("%v: %s", err, out)
	}
	for _, name := range []string{"runtime", "LeafLace.jar"} {
		path := filepath.Join(contents, "MacOS", name)
		link, err := os.Readlink(path)
		if err != nil || link != "../Resources/"+name {
			t.Fatalf("bad link %q: %v", link, err)
		}
		if _, err := os.Stat(path); err != nil {
			t.Fatal(err)
		}
	}
	// A previous packaging attempt may have left just the runtime link.
	// Re-running ln on a directory symlink could alter the bundled JRE.
	if err := os.Remove(filepath.Join(contents, "MacOS/LeafLace.jar")); err != nil {
		t.Fatal(err)
	}
	if err := exec.Command("sh", "../macos/link-resources.sh", app).Run(); err == nil {
		t.Fatal("expected the partially linked bundle to be rejected")
	}
	if _, err := os.Lstat(filepath.Join(contents, "Resources/runtime/runtime")); !os.IsNotExist(err) {
		t.Fatal("unexpected nested symlink")
	}
}
