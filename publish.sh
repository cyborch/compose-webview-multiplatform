#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOCAL_PROPS="$ROOT_DIR/local.properties"

if [[ ! -f "$LOCAL_PROPS" ]]; then
  echo "Error: local.properties not found at $LOCAL_PROPS" >&2
  exit 1
fi

read_prop() {
  local key="$1"
  awk -F= -v k="$key" '
    $0 ~ "^"k"=" {
      # Keep everything after the first '=' to avoid truncating secrets with '='.
      print substr($0, index($0, $2))
      found = 1
      exit
    }
    END {
      if (!found) exit 1
    }
  ' "$LOCAL_PROPS"
}

username="${MAVEN_CENTRAL_USERNAME:-}"
password="${MAVEN_CENTRAL_PASSWORD:-}"

if [[ -z "$username" ]]; then
  username="$(read_prop "mavenCentralUsername")" || {
    echo "Error: mavenCentralUsername is missing in local.properties" >&2
    exit 1
  }
fi

if [[ -z "$password" ]]; then
  password="$(read_prop "mavenCentralPassword")" || {
    echo "Error: mavenCentralPassword is missing in local.properties" >&2
    exit 1
  }
fi

cd "$ROOT_DIR"
exec ./gradlew publishToMavenCentral \
  -PmavenCentralUsername="$username" \
  -PmavenCentralPassword="$password" \
  "$@"

