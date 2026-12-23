//go:build !android

package main

type netMode struct {
	name string
	use  func()
}

func netModes() []netMode { return []netMode{{"표준 방법", func() {}}} }
