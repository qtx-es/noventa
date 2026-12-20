#!/bin/sh
# Builds the web version of the app and publishes it at the root of noventa.qtx.es. Usage: ./deploy-app.sh [--dry-run]
# WEB, the rsync destination of the site, comes from ~/.config/noventa/deploy.env.
set -eu
cd "$(dirname "$0")"
. "$HOME/.config/noventa/deploy.env"
: "${WEB:?}"
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk}"
./gradlew -q :shared:wasmJsBrowserDistribution
OUT=shared/build/dist/wasmJs/productionExecutable
# --delete leaves alone what is not the app's: the presentation site (info/), robots.txt and sitemap.xml, and the old /app/.
# The service worker goes last, so that a browser that finds it new finds everything it lists already there.
rsync -rltvz --delete --chmod=D755,F644 "$@" --exclude '*.map' --exclude '*.LICENSE.txt' --exclude 'sw.js' \
    --exclude '/info/' --exclude '/robots.txt' --exclude '/sitemap.xml' --exclude '/app/' "$OUT"/ "$WEB"
rsync -ltvz --chmod=F644 "$@" "$OUT"/sw.js "${WEB}sw.js"
# The app used to live in /app/. Browsers that installed it there get a worker that retires itself.
STUB="$(mktemp)"
cat > "$STUB" <<'JS'
self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', (event) => event.waitUntil(
  self.registration.unregister()
    .then(() => self.clients.matchAll({ type: 'window' }))
    .then((clients) => clients.forEach((c) => c.navigate('/'))),
));
JS
rsync -ltvz --chmod=F644 "$@" "$STUB" "${WEB}app/sw.js"
rm -f "$STUB"
