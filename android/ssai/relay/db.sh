#!/bin/bash
# A throwaway Postgres for the tests: db.sh <dir> <port>
B=$(ls -d /usr/lib/postgresql/*/bin | tail -1); rm -rf "$1"; mkdir -p "$1"; chown postgres "$1"
su postgres -c "$B/initdb -D $1/d -A trust >/dev/null && $B/pg_ctl -D $1/d -o '-p $2 -k $1 -c listen_addresses=127.0.0.1' -l $1/log -w start >/dev/null"
