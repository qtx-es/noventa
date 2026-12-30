#!/bin/sh
# Publishes the presentation site, which lives in /info/ of noventa.qtx.es (the web app is at the root: see ../deploy-app.sh).
# Usage: ./deploy.sh [--dry-run]
# WEB, the rsync destination of noventa.qtx.es, comes from ~/.config/noventa/deploy.env.
set -eu
cd "$(dirname "$0")"
. "$HOME/.config/noventa/deploy.env"
: "${WEB:?}"
./build-changelog.py
rsync -rltvz --delete --chmod=D755,F644 "$@" --exclude 'deploy.sh' --exclude '*.py' --exclude 'apache.conf' --exclude 'robots.txt' --exclude 'sitemap.xml' ./ "${WEB}info/"
# These two belong to the root of the address.
rsync -ltvz --chmod=F644 "$@" robots.txt sitemap.xml "$WEB"
