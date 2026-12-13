#!/bin/sh
# Builds the server and installs it in the container. Usage: ./deploy.sh
set -eu
cd "$(dirname "$0")"
# This network's names and addresses, kept out of the repository:
# SERVER, HOST (ssh name of the Proxmox host), CT (container id) and PROXY_IP.
. "$HOME/.config/noventa/deploy.env"
: "${SERVER:?}" "${HOST:?}" "${CT:?}" "${PROXY_IP:?}"
go test ./...
(cd .. && JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew -q assembleRelease)
apk=../app/build/outputs/apk/release/app-release.apk
[ -f "$apk" ] || { echo "no signed APK: is ~/.config/noventa/signing.properties there?" >&2; exit 1; }
CGO_ENABLED=0 GOOS=linux GOARCH=amd64 go build -trimpath -ldflags="-s -w" -o noventa-server .
tmp=$(ssh $HOST mktemp -d)
scp -q noventa-server noventa.service "$HOST:$tmp/"
sed "s/@PROXY_IP@/$PROXY_IP/" nftables.conf | ssh $HOST "cat > $tmp/nftables.conf"
ssh $HOST "pct push $CT $tmp/noventa-server /usr/local/bin/noventa-server.new --perms 755 &&
  pct push $CT $tmp/noventa.service /etc/systemd/system/noventa.service &&
  pct push $CT $tmp/nftables.conf /etc/nftables.conf &&
  pct exec $CT -- sh -c 'command -v nft >/dev/null || { apt-get update -qq && apt-get install -qq -y nftables >/dev/null; };
    systemctl enable -q nftables && systemctl restart nftables' &&
  pct exec $CT -- sh -c 'id noventa >/dev/null 2>&1 || useradd --system --no-create-home --shell /usr/sbin/nologin noventa;
    mv /usr/local/bin/noventa-server.new /usr/local/bin/noventa-server &&
    systemctl daemon-reload && systemctl enable -q noventa && systemctl restart noventa' &&
  rm -r $tmp"
scp -q "$apk" "$HOST:/tmp/noventa.apk"
ssh $HOST "pct push $CT /tmp/noventa.apk /var/lib/noventa/noventa.apk --perms 600 &&
  pct exec $CT -- chown noventa: /var/lib/noventa/noventa.apk && rm /tmp/noventa.apk"
rm noventa-server
