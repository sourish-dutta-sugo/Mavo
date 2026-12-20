#!/usr/bin/env bash
# Run on YOUR machine: downloads every encrypted artifact of a run and decrypts it.
# Usage: bash scripts/collect.sh <run_id> [private_key.pem] [out_dir]
# Default key: the one setup.sh created in ~/.mobile-agent-testers/
set -euo pipefail
export PYTHONUTF8=1   # Python on Windows writes cp1252 otherwise: titles in Arabic or Turkish would stop it
RUN=$1
REPO=$(gh repo view --json nameWithOwner -q .nameWithOwner)
PRIV=${2:-$HOME/.mobile-agent-testers/${REPO//\//_}.pem}; OUT=${3:-runs/$1}
# a clean start: what an earlier try left there makes gh refuse to extract ("file exists")
rm -rf "$OUT/enc"; mkdir -p "$OUT/enc"
# only the testers' results, one folder each (not the app, which is large, nor the build log)
ARTS=$(gh api "repos/$REPO/actions/runs/$RUN/artifacts" --paginate -q '.artifacts[] | select(.expired | not) | .name | select(startswith("results-"))')
while IFS= read -r art; do
  art=${art%$'\r'}
  [ -n "$art" ] || continue
  case "$art" in
    .*|-*|*[!A-Za-z0-9._-]*)
      echo "::error::refusing unsafe artifact name: $art"; exit 1 ;;
  esac
  gh run download "$RUN" -n "$art" -D "$OUT/enc/$art"
done <<EOF
$ARTS
EOF
for key in "$OUT"/enc/*/*.key.bin; do
  if [ -L "$key" ]; then
    echo "::error::refusing symlink key file: $key"; exit 1
  fi
  [ -f "$key" ] || { echo "No results to decrypt in run $RUN (expired after 14 days, or the run is still going)"; exit 1; }
  name=$(basename -- "$key" .key.bin); dir=$(dirname -- "$key")
  case "$name" in
    ""|enc|.*|-*|*[!A-Za-z0-9._-]*)
      echo "::error::refusing unsafe result name: $name"; exit 1 ;;
  esac
  enc="$dir/$name.tgz.enc"
  if [ -L "$enc" ] || [ ! -f "$enc" ]; then
    echo "::error::refusing missing or symlinked archive for $name"; exit 1
  fi
  if [ -L "$OUT/$name" ]; then
    echo "::error::refusing symlink output directory: $OUT/$name"; exit 1
  fi
  pass=$(openssl pkeyutl -decrypt -inkey "$PRIV" -pkeyopt rsa_padding_mode:oaep -in "$key")
  tgz="$dir/$name.tgz"
  printf '%s\n' "$pass" | openssl enc -d -aes-256-cbc -pbkdf2 -in "$enc" -pass stdin -out "$tgz"
  # The archive was built by jobs that ran untrusted code (the app's own build and the agent that
  # reads the app): allow only relative regular files and directories, refusing path traversal,
  # links (symlinks and hardlinks), and special files (FIFOs, devices).
  LIST=$(tar tzf "$tgz") || { rm -f "$tgz"; echo "::error::cannot read $name: not a tar archive"; exit 1; }
  if [ -n "$LIST" ] && printf '%s\n' "$LIST" | grep -E '(^|[/\])\.\.([/\]|$)|^[/\]|^[A-Za-z]:' >/dev/null; then
    rm -f "$tgz"; echo "::error::refusing $name: an archive member escapes the output directory"; exit 1
  fi
  LISTV=$(tar tvzf "$tgz") || { rm -f "$tgz"; echo "::error::cannot read $name: not a tar archive"; exit 1; }
  if [ -n "$LISTV" ] && printf '%s\n' "$LISTV" | grep -Ev '^[-d]' >/dev/null; then
    rm -f "$tgz"; echo "::error::refusing $name: the archive contains a link or special file"; exit 1
  fi
  mkdir -p "$OUT/$name"
  tar xzf "$tgz" -C "$OUT/$name"
  rm -f "$tgz"
  # no agent-output.json: no agent ran (map=robot, the map maker with no model)
  [ -f "$OUT/$name/results/agent-output.json" ] && python3 -c "" 2>/dev/null && python3 "$(dirname "$0")/agent_status.py" "$OUT/$name/results/agent-output.json" "$OUT/$name/results/agent-errors.txt" "$name" || true
done
echo "Decrypted into $OUT"
if python3 -c "" 2>/dev/null; then   # Windows without Python: the results are there, only the summary is skipped
  python3 "$(dirname "$0")/summarize.py" "$OUT" > "$OUT/SUMMARY.md" && echo "Summary: $OUT/SUMMARY.md"
  # opt-in: a short version to your Slack or Discord webhook, from this machine only
  [ -n "${SUMMARY_WEBHOOK_URL:-}" ] && python3 "$(dirname "$0")/notify.py" "$OUT" || true
fi
echo "How did it go? Tell us what it found, or where it got in the way: https://github.com/pierridotite/mobile-agent-testers/issues/new?template=usage-feedback.yml"
