#!/bin/bash
# 웹 화면을 빌드해 엔진에 넣고, 시험용(현재 PC)과 안드로이드용(arm64)을 만든다.
set -e
cd "$(dirname "$0")"
(cd web && npm run build)
rm -rf engine/web && cp -r web/dist engine/web
cd engine
export GOPROXY=${GOPROXY:-direct} GOFLAGS=-mod=mod
go build -trimpath -ldflags '-s -w -checklinkname=0' -o ../build/engine-host .
GOOS=android GOARCH=arm64 CGO_ENABLED=0 go build -trimpath -ldflags '-s -w -checklinkname=0' -o ../build/libhitelengine.so .
