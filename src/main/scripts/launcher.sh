#!/bin/bash
# Get the directory where the script is located
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# Execute the native binary passing all arguments
exec "$SCRIPT_DIR/cross-platform-app-${os.detected.classifier}" "$@"