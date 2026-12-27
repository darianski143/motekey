#!/bin/bash
# Makes a preview of the installer's screens that runs in any browser: ./preview.sh <folder>
set -euo pipefail
mkdir -p "$1"; cd "$(dirname "$0")"
cp ui/app.js ui/demo.js ui/logo.svg ui/dev.svg ../screen/Outfit.ttf "$1/"
sed 's#<script src="app.js">#<script src="demo.js"></script>&#' ui/index.html > "$1/index.html"
