#!/bin/sh
set -eu
cd "$(dirname "$0")/.."

if ! command -v node >/dev/null 2>&1 || ! command -v npm >/dev/null 2>&1; then
    printf '%s\n' 'Node.js 20.19+ and npm are required.' >&2
    exit 1
fi

node -e 'const [major, minor] = process.versions.node.split(".").map(Number); if (major < 20 || (major === 20 && minor < 19)) { console.error("Node.js 20.19+ is required."); process.exit(1); }'

if [ ! -d node_modules ]; then
    printf '%s\n' 'Run npm ci in backend before using this script.' >&2
    exit 1
fi

npm run build
exec npm start
