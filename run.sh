#!/bin/bash
# Start the SOMI MCP server on http://127.0.0.1:8080/mcp
# Uses Java 21 installed system-wide (macOS: brew install --cask temurin@21). Set JAVA_HOME to override.
set -e
cd "$(dirname "$0")"
if [ -z "$JAVA_HOME" ] && [ -x /usr/libexec/java_home ]; then
  if ! JAVA_HOME=$(/usr/libexec/java_home -v 21 2>/dev/null); then
    echo "Java 21 not found. Install it with: brew install --cask temurin@21" >&2
    exit 1
  fi
  export JAVA_HOME
fi
exec ./mvnw -q spring-boot:run
