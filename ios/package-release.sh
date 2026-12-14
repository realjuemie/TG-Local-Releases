#!/bin/bash
# Run only for distribution. The embedded configuration is publicly extractable.
set -euo pipefail
cd "$(dirname "$0")"
: "${TG_API_ID:?missing TG_API_ID}" "${TG_API_HASH:?missing TG_API_HASH}" "${TG_GROUP_INVITE:?missing TG_GROUP_INVITE}" "${TG_GROUP_ID:?missing TG_GROUP_ID}"
python3 - <<'PY'
import hashlib, json, os, pathlib, re, shutil, zipfile
api = int(os.environ['TG_API_ID'])
key = os.environ['TG_API_HASH']
group = os.environ['TG_GROUP_INVITE']
digest = hashlib.sha256(os.environ['TG_GROUP_ID'].encode()).hexdigest().upper()
if not (api > 0 and re.fullmatch('[0-9a-fA-F]{32}', key) and group.startswith('https://t.me/') and digest in pathlib.Path('Sources/Library.swift').read_text()):
    raise SystemExit("Invalid API or verification group configuration")
out = pathlib.Path('TGLocal-release-unsigned.ipa')
shutil.copyfile('TGLocal-unsigned.ipa',out)
name = 'Payload/TGLocal.app/LocalConfig.json'
config = dict(api_id=api,api_hash=key,group=group)
with zipfile.ZipFile(out,'a') as z:
    if name in z.namelist(): raise SystemExit('Expected an unconfigured input IPA')
    z.writestr(name,json.dumps(config))
with zipfile.ZipFile(out) as z:
    if z.testzip() or json.loads(z.read(name)) != config: raise SystemExit('Bad release package')
print(out)
PY
