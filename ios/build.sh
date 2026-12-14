#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
icons=Assets.xcassets/AppIcon.appiconset
mkdir -p "$icons"
sips -z 1024 1024 Icon.png --out "$icons/icon.png"
echo '{"images":[{"filename":"icon.png","idiom":"universal","platform":"ios","size":"1024x1024"}],"info":{"author":"xcode","version":1}}' > "$icons/Contents.json"
xcodegen generate
xcodebuild -project TGLocal.xcodeproj -scheme TGLocal -configuration Release -destination 'generic/platform=iOS' -derivedDataPath DerivedData CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO build
out=$(mktemp -d)
mkdir "$out/Payload"
ditto DerivedData/Build/Products/Release-iphoneos/TGLocal.app "$out/Payload/TGLocal.app"
test -x "$out/Payload/TGLocal.app/TGLocal"
plutil -lint "$out/Payload/TGLocal.app/Info.plist"
ditto -c -k --keepParent "$out/Payload" TGLocal-unsigned.ipa
unzip -tq TGLocal-unsigned.ipa
