#!/usr/bin/env bash
# Makes Noventa-<version>-x86_64.AppImage from the unpacked Linux app (./gradlew :desktop:createDistributable).
# Needs appimagetool on the PATH, or given as $APPIMAGETOOL.
set -euo pipefail
cd "$(dirname "$0")"
version=${1:?usage: appimage.sh VERSION}
app=build/compose/binaries/main/app/Noventa
tool=${APPIMAGETOOL:-appimagetool}
[ -d "$app" ] || { echo "missing $app: run ./gradlew :desktop:createDistributable first" >&2; exit 1; }

dir=build/AppDir
rm -rf "$dir" && mkdir -p "$dir/usr"
cp -a "$app"/. "$dir/usr/"
cp src/main/resources/icon.png "$dir/noventa.png"
cp src/main/resources/icon.png "$dir/.DirIcon"
cat > "$dir/noventa.desktop" <<D
[Desktop Entry]
Type=Application
Name=Noventa
Comment=A training diary for P90X and your own plans.
Exec=Noventa
Icon=noventa
Categories=Utility;Sports;
D
cat > "$dir/AppRun" <<'R'
#!/bin/sh
exec "$(dirname "$(readlink -f "$0")")/usr/bin/Noventa" "$@"
R
chmod +x "$dir/AppRun"
ARCH=x86_64 "$tool" --appimage-extract-and-run "$dir" "build/Noventa-$version-x86_64.AppImage" 2>&1 | tail -3
