package main

import "github.com/wlynxg/anet"

type netMode struct {
	name string
	use  func()
}

// anet 은 cgo 없이 빌드하면 안드로이드 버전을 모르고 막힌 방법을 쓰므로 직접 지정한다.
func netModes() []netMode {
	return []netMode{
		{"안드로이드 11+ 방법", func() { anet.SetAndroidVersion(11) }},
		{"표준 방법", func() { anet.SetAndroidVersion(10) }},
	}
}
