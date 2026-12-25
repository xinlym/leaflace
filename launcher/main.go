package main

import (
	"os"
	"os/exec"
	"path/filepath"
	"runtime"
)

func command(executable, platform string) *exec.Cmd {
	dir := filepath.Dir(executable)
	jar := filepath.Join(dir, "LeafLace.jar")
	if platform == "darwin" {
		java := filepath.Join(dir, "runtime/Contents/Home/bin/java")
		return exec.Command(java, "-Dapple.awt.application.name=LeafLace", "-jar", jar)
	}
	return exec.Command(filepath.Join(dir, "runtime/bin/javaw.exe"), "-jar", jar)
}

func main() {
	executable, err := os.Executable()
	if err != nil || command(executable, runtime.GOOS).Run() != nil {
		os.Exit(1)
	}
}
