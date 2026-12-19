#!/bin/sh
# Builds the web version of the app and publishes it under /app of the site. Usage: ./deploy-app.sh [--dry-run]
# WEB, the rsync destination of the site, comes from ~/.config/noventa/deploy.env.
set -eu
cd "$(dirname "$0")"
. "$HOME/.config/noventa/deploy.env"
: "${WEB:?}"
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk}"
./gradlew -q :shared:wasmJsBrowserDistribution
# --delete only inside app/: the files of the site itself are not touched. The service worker is sent last, so that a
# browser that finds it new finds everything it lists already there.
rsync -rltvz --delete --chmod=D755,F644 "$@" --exclude '*.map' --exclude '*.LICENSE.txt' --exclude 'sw.js' \
    shared/build/dist/wasmJs/productionExecutable/ "${WEB}app/"
rsync -ltvz --chmod=F644 "$@" shared/build/dist/wasmJs/productionExecutable/sw.js "${WEB}app/sw.js"
