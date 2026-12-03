# Shared by tools/it/rollback-rehearsal.sh and tools/it/compare-error-bodies.sh (source it; not run on its own).
# Switches listing on the CPP developer stack between the Spring Boot jar on the host and the WildFly WAR, the
# stack tools/it/run-integration-tests.sh leaves (postgres, artemis, wildfly with wiremock, haproxy).
#   needs: CPP_DOCKER_DIR (the cpp-developers-docker checkout); optional JAVA25, LOG_DIR, WAR (first argument
#   of the calling script, else the newest listing-service WAR in ~/.m2)

ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
: "${CPP_DOCKER_DIR:?export CPP_DOCKER_DIR (the cpp-developers-docker checkout)}"
JAVA25=${JAVA25:-/usr/lib/jvm/java-25-openjdk-amd64}
WAR=${WAR:-$(ls -t "$HOME"/.m2/repository/uk/gov/moj/cpp/listing/listing-service/*/listing-service-*.war | head -1)}
LOG_DIR=${LOG_DIR:-$ROOT/build/it}
# the newest Spring Boot jar, as tools/it/run-integration-tests.sh built it (the name carries the version)
JAR=$(ls -t "$ROOT"/listing-service/build/libs/cpp-context-listing-*.jar | grep -v -- '-plain\.jar$' | head -1)
APP_PORT=18080
WILDFLY=containers-cpp-wildfly-1
COMPOSE_BASE=(docker compose -p containers -f "$CPP_DOCKER_DIR/containers/docker-compose.yml")
COMPOSE_BOOT=("${COMPOSE_BASE[@]}" -f "$ROOT/tools/it/docker-compose.override.yml")
export LISTING_ROOT=$ROOT
mkdir -p "$LOG_DIR"

sqlv() { docker exec containers-cpp-postgres-1 psql -U listing -d listingviewstore -tAc "$1"; }
sqle() { docker exec containers-cpp-postgres-1 psql -U listing -d listingeventstore -tAc "$1"; }
fail() { echo "FAILED: $*"; exit 1; }
step() { echo; echo "== $*"; }

# stub_user <user id> <groups json file>: usersgroups answers for that user (wiremock), as the integration tests stub it
stub_user() {
  curl -fsS -o /dev/null -X POST http://localhost:8080/__admin/mappings -H 'Content-Type: application/json' -d "$(cat <<EOF
{"request":{"method":"GET","urlPath":"/usersgroups-service/query/api/rest/usersgroups/users/$1/groups"},
 "response":{"status":200,"headers":{"Content-Type":"application/json","CPPID":"$(cat /proc/sys/kernel/random/uuid)"},
             "body":$("$JAVA25/bin/java" "$ROOT/tools/it/ItTools.java" json-string "$2")}}
EOF
)"
}

boot_start() {   # boot_start <log name>
  "${COMPOSE_BOOT[@]}" up -d --no-deps --no-build --force-recreate cpp-haproxy >/dev/null
  SERVER_PORT=$APP_PORT \
  LISTING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/listingviewstore LISTING_DATASOURCE_USERNAME=listing LISTING_DATASOURCE_PASSWORD=listing \
  LISTING_EVENTSTORE_DATASOURCE_URL=jdbc:postgresql://localhost:5432/listingeventstore \
  LISTING_EVENTSTORE_DATASOURCE_USERNAME=listing LISTING_EVENTSTORE_DATASOURCE_PASSWORD=listing \
  LISTING_JMS_BROKER_URL='tcp://localhost:61616?enable1xPrefixes=true' LISTING_JMS_QUEUES=listing.handler.command,listing.controller.command \
  LISTING_SYSTEM_USER_ID=15e8fcd7-04b9-4223-a32e-6d9831c60e1b LISTING_AUTHZ_ENABLED=true LISTING_BASE_URL=http://localhost:8080 \
    nohup "$JAVA25/bin/java" -jar "$JAR" >> "$LOG_DIR/${1:-switch}-listing-service.log" 2>&1 &
  BOOT_PID=$!
  for _ in $(seq 1 90); do
    curl -fsS -o /dev/null http://localhost:8080/listing-service/actuator/health 2>/dev/null && return 0
    kill -0 $BOOT_PID 2>/dev/null || fail "Spring Boot exited, see $LOG_DIR/${1:-switch}-listing-service.log"
    sleep 2
  done
  fail "Spring Boot did not come up"
}

boot_stop() {
  kill "$BOOT_PID"                       # SIGTERM: graceful, drains the outbox
  for _ in $(seq 1 60); do kill -0 "$BOOT_PID" 2>/dev/null || break; sleep 1; done
  [ "$(sqlv 'select count(*) from event_outbox')" = 0 ] || fail "outbox not drained on shutdown"
}

wildfly_start() {
  "${COMPOSE_BASE[@]}" up -d --no-deps --no-build --force-recreate cpp-haproxy >/dev/null
  docker exec $WILDFLY sh -c 'rm -f /opt/jboss/wildfly/standalone/deployments/listing-jmx-shim.war*'
  docker exec $WILDFLY sh -c 'rm -f /opt/jboss/wildfly/standalone/deployments/listing-service.war.*'
  docker cp "$WAR" $WILDFLY:/opt/jboss/wildfly/standalone/deployments/listing-service.war
  # docker cp keeps the WAR's old mtime, which the scanner ignores after an undeploy: ask for the deployment
  docker exec $WILDFLY touch /opt/jboss/wildfly/standalone/deployments/listing-service.war.dodeploy
  for _ in $(seq 1 150); do
    docker exec $WILDFLY test -e /opt/jboss/wildfly/standalone/deployments/listing-service.war.deployed && break
    docker exec $WILDFLY test -e /opt/jboss/wildfly/standalone/deployments/listing-service.war.failed \
      && fail "WAR failed to deploy (docker exec $WILDFLY cat /opt/jboss/wildfly/standalone/log/server.log)"
    sleep 2
  done
  docker exec $WILDFLY test -e /opt/jboss/wildfly/standalone/deployments/listing-service.war.deployed || fail "WAR did not deploy"
  sleep 5
}

wildfly_stop() {
  docker exec $WILDFLY sh -c 'rm -f /opt/jboss/wildfly/standalone/deployments/listing-service.war'
  for _ in $(seq 1 60); do
    docker exec $WILDFLY sh -c 'ls /opt/jboss/wildfly/standalone/deployments/listing-service.war.* 2>/dev/null' | grep -q deployed || break
    sleep 2
  done
  sleep 3
}

# back to what the integration tests expect: Spring Boot routing and the JMX stand-in on WildFly
leave_stack_for_spring_boot() {
  "$ROOT/tools/it/jmx-shim/build.sh" >/dev/null
  docker cp "$ROOT/tools/it/jmx-shim/build/listing-jmx-shim.war" $WILDFLY:/opt/jboss/wildfly/standalone/deployments/
  "${COMPOSE_BOOT[@]}" up -d --no-deps --no-build --force-recreate cpp-haproxy >/dev/null
}
