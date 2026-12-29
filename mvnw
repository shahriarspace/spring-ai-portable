#!/usr/bin/env sh
set -eu
MAVEN_VERSION=3.9.11
BASE="${MAVEN_USER_HOME:-$HOME/.m2}/wrapper/dists/apache-maven-$MAVEN_VERSION"
MVN="$BASE/apache-maven-$MAVEN_VERSION/bin/mvn"
if [ ! -x "$MVN" ]; then
  mkdir -p "$BASE"
  ARCHIVE="$BASE/apache-maven-$MAVEN_VERSION-bin.tar.gz"
  curl -fsSL "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/$MAVEN_VERSION/apache-maven-$MAVEN_VERSION-bin.tar.gz" -o "$ARCHIVE"
  tar -xzf "$ARCHIVE" -C "$BASE"
  rm "$ARCHIVE"
fi
exec "$MVN" "$@"
