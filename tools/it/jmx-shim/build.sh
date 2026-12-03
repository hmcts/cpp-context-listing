#!/usr/bin/env bash
# Builds listing-jmx-shim.war (test environment only, see SystemCommanderShim) into build/.
set -euo pipefail
cd "$(dirname "$0")"
JDK17=${JDK17:-/usr/lib/jvm/java-17-openjdk-amd64}
rm -rf build && mkdir -p build/war/WEB-INF/classes
"$JDK17/bin/javac" --release 11 -cp "$HOME/.m2/repository/javax/servlet/javax.servlet-api/4.0.1/javax.servlet-api-4.0.1.jar" \
  -d build/war/WEB-INF/classes $(find src -name '*.java')
(cd build/war && "$JDK17/bin/jar" cf ../listing-jmx-shim.war .)
