#!/bin/sh
# Publishes the site. Usage: ./deploy.sh [--dry-run]
# WEB, the rsync destination, comes from ~/.config/noventa/deploy.env.
set -eu
cd "$(dirname "$0")"
. "$HOME/.config/noventa/deploy.env"
: "${WEB:?}"
rsync -rltvz --delete --chmod=D755,F644 "$@" --exclude '/app/' --exclude 'deploy.sh' --exclude 'apache.conf' ./ "$WEB"
