#!/usr/bin/env bash
# Installs AXe, the tool that taps and types on the iOS Simulator, at one version: the formula of a
# given commit of its Homebrew tap, which holds the checksum of the release. A newer AXe is tried with
# .github/workflows/ios-check.yml before the testers get it: 2.3.0 refused taps on GitHub's runners.
set -euo pipefail
COMMIT=${AXE_TAP_COMMIT:-3369ab3}   # 2.2.0
case "$COMMIT" in *[!0-9a-f]*) echo "AXE_TAP_COMMIT must be a commit"; exit 1 ;; esac
brew tap cameroncooke/axe >/dev/null 2>&1
TAP=$(brew --repository cameroncooke/axe)
git -C "$TAP" checkout -q "$COMMIT" -- Formula/axe.rb
HOMEBREW_NO_AUTO_UPDATE=1 brew install -q cameroncooke/axe/axe
axe --version
