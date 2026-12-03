#!/usr/bin/env bash
# Error responses, WildFly WAR vs Spring Boot jar (doc/DESIGN.md §9, P2/P3): sends the same failing requests to
# both on the same stack and data and prints status, Content-Type and body side by side, then the differences.
# Ids that change on every run (CPPID-like UUIDs, timestamps) are replaced by placeholders before comparing.
#
# Runs on the CPP developer stack after tools/it/run-integration-tests.sh, like tools/it/rollback-rehearsal.sh.
# Usage: tools/it/compare-error-bodies.sh [path/to/listing-service.war]
# Output: build/it/error-bodies/{wildfly,spring-boot}.txt and build/it/error-bodies/differences.txt
set -euo pipefail

WAR=${1:-}
. "$(dirname "$0")/stack.sh"
OUT=$LOG_DIR/error-bodies
mkdir -p "$OUT"
API=http://localhost:8080/listing-service
USER_ID=${COMPARE_USER_ID:-7a1d2f40-7d1e-4f0e-9d4e-5b0c9a7e1a02}           # Listing Officers + System Users
NO_GROUPS_USER_ID=${COMPARE_NO_GROUPS_USER_ID:-7a1d2f40-7d1e-4f0e-9d4e-5b0c9a7e1a03}
NO_GROUPS=$OUT/no-groups.json
echo '{"groups":[]}' > "$NO_GROUPS"
stub_user "$USER_ID" "$ROOT/listing-integration-test/src/test/resources/stub-data/usersgroups.get-groups-by-user.json"
stub_user "$NO_GROUPS_USER_ID" "$NO_GROUPS"

NOTE=application/vnd.listing.command.create-listing-note+json
HEARING=application/vnd.listing.search.hearing+json
HEARINGS=application/vnd.listing.search.hearings+json
ROOM=7a1d2f40-7d1e-4f0e-9d4e-5b0c9a7e1a10
UNKNOWN_HEARING=7a1d2f40-7d1e-4f0e-9d4e-5b0c9a7e1a11

# case <name> <method> <path> <user or -> <content type or -> <accept or -> <body or ->
CASES=(
  "command body breaks its schema|POST|/command/api/rest/listing/listing-note|$USER_ID|$NOTE|-|{\"courtRoomId\":\"$ROOM\",\"hearingDate\":\"2026-12-01\",\"unexpected\":true}"
  "command with an empty body|POST|/command/api/rest/listing/listing-note|$USER_ID|$NOTE|-|-"
  "command body not JSON|POST|/command/api/rest/listing/listing-note|$USER_ID|$NOTE|-|{"
  "required query parameter missing|GET|/query/api/rest/listing/hearings?allocated=true|$USER_ID|-|$HEARINGS|-"
  "boolean parameter not a boolean|GET|/query/api/rest/listing/hearings?allocated=maybe&searchDate=2026-12-01|$USER_ID|-|$HEARINGS|-"
  "date parameter not a date|GET|/query/api/rest/listing/hearings?allocated=true&searchDate=yesterday|$USER_ID|-|$HEARINGS|-"
  "integer parameter given a decimal|GET|/query/api/rest/listing/hearings/unscheduled?pageSize=1.5|$USER_ID|-|$HEARINGS|-"
  "integer parameter given text|GET|/query/api/rest/listing/hearings/unscheduled?pageSize=ten|$USER_ID|-|$HEARINGS|-"
  "command by a user in no group|POST|/command/api/rest/listing/listing-note|$NO_GROUPS_USER_ID|$NOTE|-|{\"courtRoomId\":\"$ROOM\",\"hearingDate\":\"2026-12-01\",\"noteDescription\":\"x\"}"
  "query by a user in no group|GET|/query/api/rest/listing/hearings/$UNKNOWN_HEARING|$NO_GROUPS_USER_ID|-|$HEARING|-"
  "no CJSCPPUID header on a command|POST|/command/api/rest/listing/listing-note|-|$NOTE|-|{\"courtRoomId\":\"$ROOM\",\"hearingDate\":\"2026-12-01\",\"noteDescription\":\"x\"}"
  "no CJSCPPUID header on a query|GET|/query/api/rest/listing/hearings/$UNKNOWN_HEARING|-|-|$HEARING|-"
  "query for a hearing that does not exist|GET|/query/api/rest/listing/hearings/$UNKNOWN_HEARING|$USER_ID|-|$HEARING|-"
  "unknown path|GET|/query/api/rest/listing/no-such-resource|$USER_ID|-|$HEARING|-"
  "wrong method|GET|/command/api/rest/listing/listing-note|$USER_ID|-|$NOTE|-"
  "Accept names a media type the query does not produce|GET|/query/api/rest/listing/hearings/$UNKNOWN_HEARING|$USER_ID|-|application/vnd.listing.search.unknown+json|-"
  "query asking for plain application/json|GET|/query/api/rest/listing/hearings/$UNKNOWN_HEARING|$USER_ID|-|application/json|-"
  "query with Accept */*|GET|/query/api/rest/listing/hearings/$UNKNOWN_HEARING|$USER_ID|-|*/*|-"
  "Content-Type names a media type the command does not consume|POST|/command/api/rest/listing/listing-note|$USER_ID|application/vnd.listing.command.unknown+json|-|{}"
  "command sent as plain application/json|POST|/command/api/rest/listing/listing-note|$USER_ID|application/json|-|{}"
  "hearing id not a UUID|GET|/query/api/rest/listing/hearings/not-a-uuid|$USER_ID|-|$HEARING|-"
)

capture() {   # capture <output file>
  : > "$1"
  local spec name method path user ctype accept body args out
  for spec in "${CASES[@]}"; do
    IFS='|' read -r name method path user ctype accept body <<< "$spec"
    args=(-sS -X "$method" -o "$OUT/body" -D "$OUT/headers" "$API$path")
    [ "$user" != - ] && args+=(-H "CJSCPPUID: $user")
    [ "$ctype" != - ] && args+=(-H "Content-Type: $ctype")
    [ "$accept" != - ] && args+=(-H "Accept: $accept")
    if [ "$body" != - ]; then args+=(--data-binary "$body"); elif [ "$method" = POST ]; then args+=(--data-binary ''); fi
    curl "${args[@]}" >/dev/null || true
    {
      echo "### $name"
      echo "status: $(head -1 "$OUT/headers" | awk '{print $2}')"
      echo "content-type: $(grep -i '^content-type:' "$OUT/headers" | head -1 | cut -d' ' -f2- | tr -d '\r')"
      echo "body: $("$JAVA25/bin/java" "$ROOT/tools/it/ItTools.java" normalise-body < "$OUT/body")"
      echo
    } >> "$1"
  done
  rm -f "$OUT/body" "$OUT/headers"
}

pkill -f -- '-[j]ar [^ ]*/build/libs/cpp-context-listing-[0-9][^ /]*\.jar' || true   # only the listing jar started from build/libs

step "WildFly WAR ($(basename "$WAR"))"
wildfly_stop
wildfly_start
capture "$OUT/wildfly.txt"
wildfly_stop

step "Spring Boot"
boot_start compare
capture "$OUT/spring-boot.txt"
boot_stop
leave_stack_for_spring_boot

diff -u --label wildfly --label spring-boot "$OUT/wildfly.txt" "$OUT/spring-boot.txt" > "$OUT/differences.txt" || true
echo
echo "captured $(grep -c '^### ' "$OUT/wildfly.txt") cases: $OUT/wildfly.txt, $OUT/spring-boot.txt"
echo "differences: $OUT/differences.txt ($(grep -c '^-status\|^-content-type\|^-body' "$OUT/differences.txt" || true) lines differ)"
