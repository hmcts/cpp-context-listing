#!/usr/bin/env bash
# Event JSON fidelity: run tools/fidelity/EventJsonFidelity.java on the legacy (WildFly) stack and on
# the Spring Boot stack, then diff what they produce. Exit 1 on any difference.
#
# The legacy side is built with Maven from a temporary git worktree of the legacy base branch, so
# it is exactly what WildFly listing runs today (this branch's Maven build no longer compiles).
#
# Needs: JDK 17 and JDK 25, Maven, framework artefacts in ~/.m2 (or the CPP Artifactory on VPN).
# Usage: tools/fidelity/run-event-json-fidelity.sh [workdir] [base-ref]   (default origin/team/ras)
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
WORK=${1:-$(mktemp -d)}
BASE=${2:-origin/team/ras}
JDK17=${JDK17:-/usr/lib/jvm/java-17-openjdk-amd64}
JDK25=${JDK25:-/usr/lib/jvm/java-25-openjdk-amd64}
OFFLINE=${OFFLINE:--o}
mkdir -p "$WORK"
cd "$ROOT"
WT=$(mktemp -d)
trap 'git -C "$ROOT" worktree remove --force "$WT" >/dev/null 2>&1 || true' EXIT
git -C "$ROOT" worktree add --detach "$WT" "$BASE" >/dev/null

# event name -> generated/hand-written class, from the @Event annotations in listing-domain-event
"$JDK25/bin/java" tools/it/ItTools.java event-index "$WORK/index.tsv"

EXAMPLES=(listing-event/listing-event-listener/src/yaml/json listing-event/listing-event-listener/src/test/resources)

# ---- legacy stack -----------------------------------------------------------------------------
(cd "$WT" && JAVA_HOME=$JDK17 mvn $OFFLINE -q -Denforcer.skipMoJLatestInterfacesRule=true -pl listing-domain/listing-domain-event -am package \
    dependency:build-classpath -DskipTests -Dmdep.outputFile="$WORK/legacy-cp.txt" >/dev/null)
LEGACY_JAR=$(ls "$WT"/listing-domain/listing-domain-event/target/listing-domain-event-*.jar | grep -vE 'sources|tests' | head -1)
LEGACY_CP="$LEGACY_JAR:$(cat "$WORK/legacy-cp.txt")"
mkdir -p "$WORK/legacy-classes"
"$JDK17/bin/javac" -d "$WORK/legacy-classes" -cp "$LEGACY_CP" tools/fidelity/EventJsonFidelity.java
"$JDK17/bin/java" -cp "$WORK/legacy-classes:$LEGACY_CP" EventJsonFidelity \
    uk.gov.justice.services.common.converter.jackson.ObjectMapperProducer javax.json.JsonObject \
    "$WORK/index.tsv" "$WORK/legacy" "${EXAMPLES[@]}"

# ---- Spring Boot stack ------------------------------------------------------------------------
cat > "$WORK/cp.init.gradle" <<'EOF'
allprojects {
    tasks.register('printRuntimeClasspath') {
        dependsOn 'classes'
        doLast { println "CP=" + project.sourceSets.main.runtimeClasspath.asPath }
    }
}
EOF
BOOT_CP=$(JAVA_HOME=$JDK25 ./gradlew -q --no-daemon -I "$WORK/cp.init.gradle" \
    :listing-domain:listing-domain-event:printRuntimeClasspath 2>/dev/null | sed -n 's/^CP=//p')
mkdir -p "$WORK/boot-classes"
"$JDK25/bin/javac" -d "$WORK/boot-classes" -cp "$BOOT_CP" tools/fidelity/EventJsonFidelity.java
"$JDK25/bin/java" -cp "$WORK/boot-classes:$BOOT_CP" EventJsonFidelity \
    uk.gov.justice.services.common.converter.jackson.ObjectMapperProducer jakarta.json.JsonObject \
    "$WORK/index.tsv" "$WORK/boot" "${EXAMPLES[@]}"

# ---- compare ----------------------------------------------------------------------------------
if diff -r "$WORK/legacy" "$WORK/boot" > "$WORK/diff.txt"; then
    echo "PASS: legacy and Spring Boot outputs are byte-identical ($(ls "$WORK/legacy" | wc -l) files) — $WORK"
else
    echo "FAIL: outputs differ — see $WORK/diff.txt"
    exit 1
fi
