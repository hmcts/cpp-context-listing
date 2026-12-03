#!/usr/bin/env bash
# Runs listing-integration-test — unchanged, with Maven, exactly as runIntegrationTests.sh does — against the
# Spring Boot listing-service instead of the WildFly WAR.
#
# The CPP developer stack (cpp-developers-docker, $CPP_DOCKER_DIR) is used as it is, from its existing local
# images (no rebuild, no image prune, no volume wipe):
#   - PostgreSQL (listingviewstore, and listingeventstore, which the relay keeps in sync for rollback (§6) and
#     the tests check and empty),
#   - Artemis (the tests publish and listen on jms.topic.public.event / jms.topic.listing.event),
#   - WildFly with ONLY the wiremock war (the tests stub every other context through it) and a stand-in for the
#     listing WAR's JMX system-command MBean (tools/it/jmx-shim; FeatureStubber calls it),
#   - haproxy on :8080 with one extra route (tools/it/haproxy.cfg): /listing-service -> the jar on the host.
# The listing jar runs on the host with the configuration the WildFly IT stack gave the WAR through JNDI.
#
# Usage: tools/it/run-integration-tests.sh [extra Maven args, e.g. -Dit.test=ListingNoteIT]
#   RERUNS=n  failsafe reruns of a failing test (default 4, as runIntegrationTests.sh)
#   KEEP=1    leave the jar running afterwards
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/../.." && pwd)
: "${CPP_DOCKER_DIR:?export CPP_DOCKER_DIR (the cpp-developers-docker checkout)}"
JAVA25=${JAVA25:-/usr/lib/jvm/java-25-openjdk-amd64}
JDK17=${JDK17:-/usr/lib/jvm/java-17-openjdk-amd64}
APP_PORT=18080
LOG_DIR=${LOG_DIR:-$ROOT/build/it}
WIREMOCK_WAR=$HOME/.m2/repository/uk/gov/justice/services/wiremock-service/17.0.0/wiremock-service-17.0.0.war
export LISTING_ROOT=$ROOT
COMPOSE=(docker compose -p containers -f "$CPP_DOCKER_DIR/containers/docker-compose.yml" -f "$ROOT/tools/it/docker-compose.override.yml")

mkdir -p "$LOG_DIR"

echo "== stack: postgres, artemis, wildfly (wiremock only), haproxy with the listing route"
"${COMPOSE[@]}" up -d --no-deps --no-build cpp-postgres cpp-artemis cpp-wildfly cpp-wildfly-haproxy-socat
"${COMPOSE[@]}" up -d --no-deps --no-build --force-recreate cpp-haproxy
docker exec containers-cpp-wildfly-1 sh -c 'rm -f /opt/jboss/wildfly/standalone/deployments/listing-service*'
docker cp "$WIREMOCK_WAR" containers-cpp-wildfly-1:/opt/jboss/wildfly/standalone/deployments/
# the listing WAR's JMX system-command MBean, which FeatureStubber calls (see tools/it/jmx-shim)
"$ROOT/tools/it/jmx-shim/build.sh"
docker cp "$ROOT/tools/it/jmx-shim/build/listing-jmx-shim.war" containers-cpp-wildfly-1:/opt/jboss/wildfly/standalone/deployments/
for _ in $(seq 1 90); do
  curl -fsS -o /dev/null http://localhost:8080/__admin/mappings && break
  sleep 2
done
curl -fsS -o /dev/null http://localhost:8080/__admin/mappings || { echo "wiremock did not come up"; exit 1; }

echo "== listing-service jar"
(cd "$ROOT" && ./gradlew --offline -q :listing-service:bootJar)
# the jar just built, whatever the version (build.gradle's default or ARTEFACT_VERSION); never a stale one
JAR=$(ls -t "$ROOT"/listing-service/build/libs/cpp-context-listing-*.jar | grep -v -- '-plain\.jar$' | head -1)
echo "jar: $(basename "$JAR")"
pkill -f -- '-[j]ar [^ ]*/build/libs/cpp-context-listing-[0-9][^ /]*\.jar' || true   # only the listing jar started from build/libs
SERVER_PORT=$APP_PORT \
LISTING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/listingviewstore \
LISTING_DATASOURCE_USERNAME=listing LISTING_DATASOURCE_PASSWORD=listing \
LISTING_EVENTSTORE_DATASOURCE_URL=jdbc:postgresql://localhost:5432/listingeventstore \
LISTING_EVENTSTORE_DATASOURCE_USERNAME=listing LISTING_EVENTSTORE_DATASOURCE_PASSWORD=listing \
LISTING_WILDFLY_ROLLBACK_SUPPORT=${LISTING_WILDFLY_ROLLBACK_SUPPORT:-true} \
LISTING_JMS_BROKER_URL='tcp://localhost:61616?enable1xPrefixes=true' \
LISTING_JMS_QUEUES=listing.handler.command,listing.controller.command \
LISTING_SYSTEM_USER_ID=15e8fcd7-04b9-4223-a32e-6d9831c60e1b \
LISTING_AUTHZ_ENABLED=true LISTING_BASE_URL=http://localhost:8080 \
  nohup "$JAVA25/bin/java" -jar "$JAR" > "$LOG_DIR/listing-service.log" 2>&1 &
APP_PID=$!
[ -n "${KEEP:-}" ] || trap 'kill $APP_PID 2>/dev/null || true' EXIT
for _ in $(seq 1 90); do
  curl -fsS -o /dev/null "http://localhost:$APP_PORT/listing-service/actuator/health" && break
  kill -0 $APP_PID 2>/dev/null || { echo "listing-service exited, see $LOG_DIR/listing-service.log"; exit 1; }
  sleep 2
done
curl -fsS -o /dev/null http://localhost:8080/listing-service/actuator/health || { echo "haproxy does not reach listing-service"; exit 1; }

echo "== listing-integration-test (unchanged; Maven, as runIntegrationTests.sh)"
cd "$ROOT"
JAVA_HOME=$JDK17 mvn -o -B verify -pl listing-integration-test -Plisting-integration-test -DINTEGRATION_HOST_KEY=localhost \
  -Dfailsafe.rerunFailingTestsCount="${RERUNS:-4}" -Denforcer.skipMoJLatestInterfacesRule=true "$@"
