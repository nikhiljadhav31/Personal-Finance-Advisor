#!/usr/bin/env sh
# Script-only Maven wrapper: downloads the distribution declared in
# .mvn/wrapper/maven-wrapper.properties on first use. No jar is required,
# which matters because *.jar is gitignored in this repository.
set -e

SCRIPT="$0"
while [ -h "$SCRIPT" ]; do
  DIR="$(cd -P "$(dirname "$SCRIPT")" >/dev/null 2>&1 && pwd)"
  SCRIPT="$(readlink "$SCRIPT")"
  case "$SCRIPT" in
    /*) ;;
    *) SCRIPT="$DIR/$SCRIPT" ;;
  esac
done
BASE_DIR="$(cd -P "$(dirname "$SCRIPT")" >/dev/null 2>&1 && pwd)"

PROPERTIES="$BASE_DIR/.mvn/wrapper/maven-wrapper.properties"
if [ ! -f "$PROPERTIES" ]; then
  echo "Missing $PROPERTIES" >&2
  exit 1
fi

DISTRIBUTION_URL="$(sed -n 's/^distributionUrl=//p' "$PROPERTIES" | tr -d '\r')"
if [ -z "$DISTRIBUTION_URL" ]; then
  echo "distributionUrl is not set in $PROPERTIES" >&2
  exit 1
fi

DISTRIBUTION_NAME="$(basename "$DISTRIBUTION_URL" -bin.zip)"
MAVEN_HOME_PARENT="${MAVEN_USER_HOME:-$HOME/.m2}/wrapper/dists"
MAVEN_HOME="$MAVEN_HOME_PARENT/$DISTRIBUTION_NAME"

if [ ! -x "$MAVEN_HOME/bin/mvn" ]; then
  echo "Downloading $DISTRIBUTION_URL"
  mkdir -p "$MAVEN_HOME_PARENT"
  TMP_ZIP="$MAVEN_HOME_PARENT/$DISTRIBUTION_NAME.zip"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL -o "$TMP_ZIP" "$DISTRIBUTION_URL"
  elif command -v wget >/dev/null 2>&1; then
    wget -q -O "$TMP_ZIP" "$DISTRIBUTION_URL"
  else
    echo "Neither curl nor wget is available to download Maven" >&2
    exit 1
  fi
  unzip -q -o "$TMP_ZIP" -d "$MAVEN_HOME_PARENT"
  rm -f "$TMP_ZIP"
  chmod +x "$MAVEN_HOME/bin/mvn"
fi

exec "$MAVEN_HOME/bin/mvn" "$@"
