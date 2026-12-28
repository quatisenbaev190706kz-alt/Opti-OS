#!/bin/sh
# The C compiler for the C in our dependencies (SQLite, ring): plain clang plus
# the headers of musl. The library itself comes with Rust.
here=$(cd "$(dirname "$0")/.." && pwd)
exec clang -nostdlibinc -isystem "$here/third_party/musl/include" "$@"
