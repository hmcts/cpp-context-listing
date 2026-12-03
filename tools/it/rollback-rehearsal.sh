#!/usr/bin/env bash
# Round-trip rollback rehearsal (doc/DESIGN.md §6, §10): Spring Boot -> WildFly WAR -> Spring Boot -> WildFly WAR
# on the same data, with no step other than the deploys. Proves that
#   - WildFly rebuilds an aggregate from event_log rows Spring Boot wrote (an edit only succeeds if it can),
#   - Spring Boot's re-entry catch-up picks up what WildFly wrote, and stream positions and event numbers carry on
#     contiguously across every switch, with nothing left unnumbered or queued.
# Uses the listing-note commands (ListingNote.editNote emits only when the note exists in the rebuilt aggregate).
#
# Runs on the CPP developer stack after tools/it/run-integration-tests.sh (postgres, artemis, wildfly with
# wiremock). Usage: tools/it/rollback-rehearsal.sh [path/to/listing-service.war]
set -euo pipefail

WAR=${1:-}
. "$(dirname "$0")/stack.sh"
BASE=http://localhost:8080/listing-service/command/api/rest/listing
USER_ID=${REHEARSAL_USER_ID:-7a1d2f40-7d1e-4f0e-9d4e-5b0c9a7e1a01}

# an authorised user, as the integration tests stub one (usersgroups via wiremock)
stub_user "$USER_ID" "$ROOT/listing-integration-test/src/test/resources/stub-data/usersgroups.get-groups-by-user.json"

command() {   # command <path> <media type> <json>
  local code
  code=$(curl -sS -o /dev/null -w '%{http_code}' -X POST "$BASE$1" -H "CJSCPPUID: $USER_ID" \
         -H "Content-Type: application/vnd.listing.command.$2+json" -d "$3")
  [ "$code" = 202 ] || fail "POST $1 ($2) answered $code"
}

note_text() { sqlv "select note from listing_notes where id = '$1'" 2>/dev/null || true; }

wait_for() {  # wait_for <description> <command that must print the expected value> <expected>
  for _ in $(seq 1 60); do [ "$(eval "$2")" = "$3" ] && return 0; sleep 1; done
  fail "$1: expected '$3', got '$(eval "$2")'"
}

check_event_store() {   # numbers contiguous, nothing unnumbered or queued, positions contiguous per stream
  [ "$(sqle "select count(*) from event_log where event_number is null")" = 0 ] || fail "unnumbered events left"
  [ "$(sqle "select count(*) from publish_queue")" = 0 ] || fail "events left in publish_queue"
  [ "$(sqle "select count(*) from (select event_number, lag(event_number) over (order by event_number) prev from event_log) x where prev is not null and event_number <> prev + 1")" = 0 ] \
    || fail "event_number has gaps"
  [ "$(sqle "select count(*) from (select position_in_stream, row_number() over (partition by stream_id order by position_in_stream) rn from event_log) x where position_in_stream <> rn")" = 0 ] \
    || fail "a stream's positions are not contiguous"
}

positions() { sqle "select string_agg(position_in_stream::text, ',' order by position_in_stream) from event_log where stream_id = '$1'"; }

ROOM1=$(cat /proc/sys/kernel/random/uuid); ROOM2=$(cat /proc/sys/kernel/random/uuid)
pkill -f -- '-[j]ar [^ ]*/build/libs/cpp-context-listing-[0-9][^ /]*\.jar' || true   # only the listing jar started from build/libs
wildfly_stop

step "1. Spring Boot: create note N1"
boot_start rehearsal
command /listing-note create-listing-note "{\"courtRoomId\":\"$ROOM1\",\"hearingDate\":\"2026-12-01\",\"noteDescription\":\"N1 by Spring Boot\"}"
N1=$(sqlv "select id from listing_notes where court_room_id = '$ROOM1'")
[ -n "$N1" ] || fail "N1 not in the viewstore"
wait_for "N1 in event_log" "positions $N1" "1"
boot_stop; check_event_store

step "2. WildFly WAR ($(basename "$WAR")): edit N1 (needs N1's Spring Boot events), create N2"
wildfly_start
command "/listing-notes/$N1" edit-listing-note '{"noteDescription":"N1 edited by WildFly"}'
wait_for "WildFly applied its edit" "note_text $N1" "N1 edited by WildFly"
wait_for "N1 positions" "positions $N1" "1,2"
command /listing-note create-listing-note "{\"courtRoomId\":\"$ROOM2\",\"hearingDate\":\"2026-12-01\",\"noteDescription\":\"N2 by WildFly\"}"
wait_for "N2 in the viewstore" "sqlv \"select count(*) from listing_notes where court_room_id = '$ROOM2'\"" "1"
N2=$(sqlv "select id from listing_notes where court_room_id = '$ROOM2'")
wait_for "N2 positions" "positions $N2" "1"
wildfly_stop; check_event_store

step "3. Spring Boot again: re-entry catch-up, then edit N1 and N2"
boot_start rehearsal
command "/listing-notes/$N1" edit-listing-note '{"noteDescription":"N1 edited by Spring Boot"}'
command "/listing-notes/$N2" edit-listing-note '{"noteDescription":"N2 edited by Spring Boot"}'
[ "$(note_text "$N1")" = "N1 edited by Spring Boot" ] || fail "Spring Boot's edit of N1 not applied"
[ "$(note_text "$N2")" = "N2 edited by Spring Boot" ] || fail "Spring Boot's edit of N2 (a WildFly note) not applied"
wait_for "N1 positions" "positions $N1" "1,2,3"
wait_for "N2 positions" "positions $N2" "1,2"
boot_stop; check_event_store

step "4. WildFly WAR again: edit N1 and N2"
wildfly_start
command "/listing-notes/$N1" edit-listing-note '{"noteDescription":"N1 edited by WildFly again"}'
command "/listing-notes/$N2" edit-listing-note '{"noteDescription":"N2 edited by WildFly again"}'
wait_for "WildFly applied its second edit of N1" "note_text $N1" "N1 edited by WildFly again"
wait_for "WildFly applied its edit of N2" "note_text $N2" "N2 edited by WildFly again"
wait_for "N1 positions" "positions $N1" "1,2,3,4"
wait_for "N2 positions" "positions $N2" "1,2,3"
wildfly_stop; check_event_store

step "5. Spring Boot again, to leave the stack as the integration tests expect"
leave_stack_for_spring_boot

echo
echo "REHEARSAL PASSED: Spring Boot -> WildFly -> Spring Boot -> WildFly on the same data; event_log complete and contiguous"
