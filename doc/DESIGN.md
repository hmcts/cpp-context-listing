# Listing on Spring Boot: design and decisions

**This is the only design document** for the migration of cpp-context-listing to Spring Boot
(branch `team/boot`). It holds every decision, current or superseded, the reasoning behind the big
ones, the design as it stands, how to work on the code, and what is still open. There are no
separate ADRs, decision records or review notes (D25). The published page is generated from this file.

- **Last updated:** 2026-12-01
- **Keeping it current:** change this file in the same pull request as any change to the design or to
  a decision. A new decision gets a row in §1; a reversed one keeps its row and moves to "Superseded".
- **Status words:** **BUILT** (on `team/boot` now), **PLANNED** (decided, not built), **OPEN** (not
  decided or not done). Decisions are *Accepted*, *Proposed* (awaiting the owner) or *Superseded*.

## Contents

1. [Decision log](#1-decision-log)
2. [Requirements](#2-requirements)
3. [Architecture](#3-architecture)
4. [How a request and an event flow](#4-how-a-request-and-an-event-flow)
5. [Aggregates rebuilt from the viewstore](#5-aggregates-rebuilt-from-the-viewstore)
6. [Event store and rollback to WildFly](#6-event-store-and-rollback-to-wildfly)
7. [Databases](#7-databases)
8. [Configuration](#8-configuration)
9. [Differences from WildFly](#9-differences-from-wildfly)
10. [Before go-live](#10-before-go-live)
11. [Testing](#11-testing)
12. [Why: the main decisions](#12-why-the-main-decisions)
13. [Working on the code](#13-working-on-the-code)
14. [Problems solved during the migration](#14-problems-solved-during-the-migration)
15. [Phase 0 findings](#15-phase-0-findings)

## 1. Decision log

Newest last. "Detail" points to where the reasoning is in this document.

### Current

| # | Date | Decision | Status | Detail |
|---|---|---|---|---|
| D1 | 2026-11-20 | Build with Gradle 9.9.1 on Java 25 and the latest GA Spring Boot (4.1.2). Migrate in place, module by module. | Accepted | §12.1 |
| D2 | 2026-11-20 | Event POJOs: run the Justice generator once and keep its output in the repository. | Accepted as default | §12.2 |
| D3 | 2026-11-20 | Keep the existing handlers, aggregates, listeners and processors. Port the framework API they use into `listing-domain-common` with the same class names (`uk.gov.moj.cpp.listing.domain.framework.*`; `framework-api-domain` keeps its package), so business modules change only in imports. | Accepted | §13 |
| D4 | 2026-11-20 | The framework's `@Value` becomes Spring's `@Value`, with the same keys and defaults. | Accepted | §13 |
| D5 | 2026-11-20 | The JAX-RS runtime is RESTEasy 6.2, as on WildFly (not Jersey). | Accepted | §14 |
| D6 | 2026-11-20 | `DocumentGeneratorClient` posts to the document generator's `/render` itself, reproducing the platform client's request. | Accepted | §14 |
| D7 | 2026-11-28 | Access control with `cp-auth-rules-filter` and listing's existing Drools rules. "System user" means membership of the `System Users` group, as in courtscheduler. Off by default; on in every real environment. | Accepted | §9 P1 |
| D8 | 2026-11-28 | CI is courtscheduler's GitHub Actions, adapted. Amended 2026-12-03: `azure-pipelines.yaml` is removed from `team/boot`, as courtscheduler removed its own: it ran the WildFly validation (Maven, which no longer compiles on this branch), so every push failed there and duplicated GitHub Actions. The WildFly line (`team/ras`, `main`) keeps it, so the rollback WAR is still built; merging `team/boot` into `main` ends that, so do it only when WildFly is retired. | Accepted; amended (owner: "go ahead and push it") | §13 |
| D9 | 2026-11-28 | No CPP-only artifacts in the build: `MeridianUtil` ported (its source is public, `hmcts/cpp-platform-libraries@17.104.4`), core-domain schemas vendored. | Accepted | §13 |
| D10 | 2026-11-28 | Persistence ITs run on the Liquibase schema, with a bulk-delete cleanup, as courtscheduler. | Accepted | §11 |
| D11 | 2026-11-28 | Fail fast: a failing command answers 500, instead of 202 plus a dead-letter message. | Accepted | §9 P7 |
| D12 | 2026-11-28 | The two progression REST clients are regenerated from `17.104.308-CCSPH2-SNAPSHOT`. | Accepted | §13 |
| D13 | 2026-11-28 | `envelope.validation.exception.handler` keeps the framework default (validation failures of sent envelopes are ignored). Not set on STE26. If an environment ever sets it, the value must name the ported class. | Accepted | §8 |
| D14 | 2026-11-28 | PMD is handled later. The workflow is kept; PMD is not in the Gradle build. | Accepted (deferred) | §10 |
| D15 | 2026-11-28 | Aggregates are rebuilt from the viewstore plus a small `viewstore_supplement` table, never from `event_log` and not from snapshots. Listeners run in the command transaction. | Accepted; amended by D20 | §5 |
| D16 | 2026-11-28 | MI is out of scope for the migration: no MI events and no MI endpoint are built. | Accepted; amended by D20 and D24 | §6 |
| D17 | 2026-11-28 | The integration tests ran against the Spring Boot jar with one helper changed (`ListingEventStoreUtility` checked the viewstore instead of `event_log`). | Superseded 2026-12-01 by D19: reverted, the tests are unchanged | §11 |
| D18 | 2026-11-30 | Rollback to WildFly is a plain redeploy of the old WAR, with no tool and no manual data fix. | Accepted (owner requirement) | §6 |
| D19 | 2026-11-30 | Spring Boot keeps `event_log` and `event_stream` in sync through an outbox in the viewstore and a relay. It never touches `publish_queue`, `pre_publish_queue`, `published_event` or `snapshot`. | Accepted; **BUILT** 2026-12-01 | §6 |
| D20 | 2026-11-30 | The relay is the only publisher of `listing.event`: after the `event_log` row exists, in `event_number` order, with positions and event numbers, as WildFly did. While D24's setting is on, MI keeps reading the topic and `event_log` unchanged. | Accepted; **BUILT** 2026-12-01 | §6 |
| D21 | 2026-11-30 | Build the relay as a reusable, context-neutral library, not as a port of the framework's event-store modules. For each later context, the deciding question is whether its aggregates can be rebuilt without reading `event_log`. | Accepted (owner, 2026-12-01: "framework code should be reusable"); **BUILT** | §12.3 |
| D22 | 2026-11-30 | Returning from WildFly to Spring Boot is also a plain deploy, through a re-entry catch-up at start-up. The two runtimes never run at once (`Recreate`; the move to Spring Boot needs none, D30). | Accepted; **BUILT** 2026-12-01 | §6 |
| D23 | 2026-11-30 | The rollback window: until it ends, every change to events, viewstore schema or subscriptions also goes into the WAR or is held back. | Proposed; to agree with the team | §6 |
| D24 | 2026-11-30 | `LISTING_WILDFLY_ROLLBACK_SUPPORT`, default `true` for the first production deployment. Setting it to `false` ends the rollback window, one-way, and only once MI is off listing's event store. | Accepted; **BUILT** 2026-12-01 | §6 |
| D25 | 2026-11-30 | One design document: this file. No separate ADRs, decision records, migration, review or breaking-change documents or worklogs for this migration; the project CLAUDE.md's ADR and HTML-artifact steps are not used here (their content lives in §1 and §12). The only page is a published view generated from this file with figures, never edited by hand. | Accepted (owner) | §13 |
| D26 | 2026-12-01 | The ported Justice framework code moves out of listing into the reusable module `framework/cp-framework-compat`, under the framework's **original package names** (`uk.gov.justice.services.*`, `uk.gov.justice.domain.*`). Code written against the framework (listing's now, progression's and hearing's later) compiles against it with no import changes; listing's business modules are back to their original imports. | Accepted (owner: "framework related code should be reusable"); **BUILT** | §13 |
| D28 | 2026-12-01 | The private-event processor skips a copy of an event it has already handled: it records the event id in `event_relay_processed` (`ProcessedEvents`, in `framework/event-store-relay`) in the same transaction as its work. The relay delivers at least once, and the processor, unlike the listener, has no position check on either runtime; a copy would, for example, send XHIBIT a second court list. A failed attempt leaves no row, so a redelivery still retries. | Accepted (audit of the consumers, 2026-12-01); **BUILT** | §6 |
| D29 | 2026-12-01 | No JMX system commands on Spring Boot (`spring.jmx.enabled=false`). `runSystemCommand.sh` and `listing-selective-catchup/` (a viewstore rebuild from `event_log`) are removed. Each WildFly command's replacement is in §9 "System commands". The integration tests' JMX stand-in (`tools/it/jmx-shim`) stays: the unchanged tests call `REFRESH_FEATURE_CACHE`. | Accepted (owner: "document and remove the JMX commands") | §9 |
| D30 | 2026-12-01 | Deploy listing the way listingcourtscheduler switched runtime in `cpp-aks-deploy`: two helmsman apps on one image tag, picked by the tag (`jdk17` → WildFly). The Spring Boot app keeps the release name `listing-service`, so moving to it is one in-place `helm upgrade` that deletes WildFly's Deployment rather than rolling it; WildFly becomes release `listingwf-service`. This replaces `Recreate` (D22) for the move to Spring Boot. Configured for STE only at first; a guard refuses a Spring Boot tag elsewhere. Patch drafted, not raised (§8). | Accepted (owner: "draft the aks-deploy patch") | §8 |
| D31 | 2026-12-01 | The generated clients' host is configurable, `LISTING_CLIENTS_HOST` (default `localhost`, as on WildFly). In AKS, WildFly reaches other contexts through an Istio Sidecar binding `127.0.0.1:8080` that selects WildFly pods only; the Spring Boot pod calls the stack's internal host on 8080 directly, where that Sidecar forwards. | Accepted | §8 |
| D32 | 2026-12-01 | One copy of every generated POJO, all in `listing-domain-event`. Before, four modules each kept their own copy of the shared classes (287 classes, 545 extra files); the jar loaded one per name, and 20 had different shapes in different modules, so each module compiled against a copy that might not be the one that ran. Where copies differ, the copy the jar already loaded is kept (`CONFLICTS` in `tools/pojo/MergeGeneratedPojos.java`), so the jar's classes are byte-identical to before. | Accepted (owner: "go ahead with the single POJO module") | §12.2 |
| D33 | 2026-12-03 | The relay runs only on its own background thread: after each commit the committing thread just asks it to run (commits waiting for the same run share it), and a poller picks up crash leftovers. The request thread never relays and never waits for lock 42, so the API may answer before the events are stored and published, as on WildFly, whose publishing was also asynchronous. Replaces D27 and removes `LISTING_RELAY_INLINE`. The relay code was simplified at the same time, with no change of behaviour (`EventStore` on a `JdbcTemplate` bound to the locked connection, one lock helper, one drain loop, one transaction helper): 951 → 822 lines. Checked 2026-12-03: relay tests 19/0, unit 2,640/0 failed/2 skipped, docker IT 338/0/3, rollback rehearsal passed. | Accepted (owner: "the relay should be in the background thread"); **BUILT** | §6 |
| D34 | 2026-12-03 | The court-list publish status query (`courtListPublishStatus`, `CourtListPublishStatusJdbcRepository`) is fixed. It matched rows on `last_updated` alone, so it could also return rows of another court centre, list type or date that shared a timestamp: "publish for all crown courts" writes one row per centre at the same instant, which made `PublishCourtListIT.publishFinalCourtListsForAllCrownCourts` fail now and then (2 of the 6 runs on 2026-12-03). It now matches (list type, `last_updated`) as a pair and repeats the centre, date and week-commencing filters, so it returns what the query always meant: the latest status of each requested list type for that centre. A deliberate difference from WildFly (P15). Checked 2026-12-03: an SQL reproduction (the old query returned another centre's row and a stale FINAL; the new one only the two right rows), unit 2,640/0/2, docker IT 338/0/3, `PublishCourtListIT` 3 of 3 solo runs. | Accepted (owner: "fix the query"); **BUILT** | §9 |

### Superseded

| Date | Decision | Superseded by |
|---|---|---|
| 2026-05 | The May 2026 proposal ("Modernising listing"): keep `listing-event-processor` on WildFly with a bespoke outbox | The 2026-10-06 final architecture, then D3, D15, D19 |
| 2026-09 / 10 | Options 003–008 (MI pull, private outbox, hand-rolled MI feed, frozen WildFly emitter, the 17.105 pull analysis) | The 2026-10-06 final architecture, then D15–D24 |
| 2026-10-06 | Final architecture, §5: remove the aggregates and merge listener logic into the commands | D3, D15: the existing classes are kept, aggregates rebuilt from the viewstore |
| 2026-10-06 | Final architecture, §7: write only the 16 MI events to `event_log`, so MI needs no change | D15, D16 (no event store), then D19 (all events, for rollback) |
| 2026-10-06 | Final architecture, §4.2: keep returning 202 even when processing fails | D11 (fail fast, 500) |
| 2026-10-06 | Final architecture: no change of any kind to `cpp-context-mi-reportdata` | Holds while `LISTING_WILDFLY_ROLLBACK_SUPPORT=true`; D24 requires MI to change before the setting is turned off |
| 2026-10-06 | Delivery plan and implementation plan: PR slicing, gates, and the MIGRATION/REVIEW/breaking document trio | The in-place migration as carried out (§13); D25 (one document). The courtscheduler conventions still apply through D1 and D7–D9 |
| 2026-11-20 | Default for the command side: port the framework's event store | D15 (2026-11-28) |
| 2026-11-30 | The relay copies events into the event store after the command thread has published them | D20 (the relay publishes) |
| 2026-11-30 | On return from WildFly, Spring Boot refuses to start until WildFly's listener has caught up | D22 (Spring Boot applies those events itself, from `event_log`) |
| 2026-11-30 | The relay runs on its own thread soon after commit | D27 (inline, on the committing thread) |
| 2026-12-01 | D27: the relay runs on the committing thread straight after commit (`LISTING_RELAY_INLINE=true`) and only *tries* lock 42 there | D33 (background thread only) |
| 2026-11-20 | The framework port lives in `listing-domain-common` under `uk.gov.moj.cpp.listing.domain.framework.*` (D3's package) | D26 (reusable module, original packages) |
| 2026-11-30 | `doc/DESIGN.md` as the main document, with the other documents kept beside it | D25 (the only document) |

## 2. Requirements

- **No external contract changes.** REST paths, media types, request and response bodies, authorisation, public events in and out, and private events on `listing.event` stay as they are. The existing integration tests are the proof and run with one helper changed (§11).
- **Minimal, reviewable diff.** Modules are migrated in place, and the framework types the code uses are provided locally under the same names, so handlers, aggregates, listeners and processors compile unchanged.
- **Same libraries as courtscheduler:** `cp-auth-rules-filter` 1.0.10, `cp-audit-filter-springboot` 1.0.5, everit-json-schema 1.14.6, OpenAPI-generated interfaces, logstash JSON logging, Liquibase.
- **Rollback to WildFly is a redeploy of the old WAR:** no tool and no manual data fix (D18), for as long as the rollback window is open (D23, D24).

## 3. Architecture

```mermaid
flowchart LR
  clients[UIs and other services] -->|REST, unchanged| api
  subgraph svc[listing-service: one Spring Boot jar]
    api[REST API: OpenAPI-generated interfaces, auth and audit filters]
    subgraph tx[command transaction, one commit, viewstore DB]
      h[command handlers] --> agg[aggregates rebuilt from viewstore + viewstore_supplement]
      agg --> lis[event listeners write the viewstore]
      lis --> ob[stream position + event_outbox]
    end
    api --> h
    relay[event-store relay]
    pp[private-event processors]
    pub[public-event processors]
  end
  ob -. after commit .-> relay
  relay -->|event_stream, event_log, numbered| es[(listingeventstore)]
  relay -->|publish in event_number order| topic{{listing.event}}
  topic --> pp
  topic --> mi[MI reportdata]
  es -. gap fill .-> mi
  pubtopic{{public.event}} --> pub --> h
  pp --> pubtopic
  tx --- vs[(listingviewstore)]
  es -. after a rollback .-> wf[old WildFly WAR]
```

| Part                                   | Status              | What it is                                                                                                                                                                                                                                                                                                                                  |
| -------------------------------------- | ------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| REST API                               | **BUILT**   | `CommandApiController` and `QueryApiController` implement interfaces generated from `openapi/listing-api.openapi.yml`, which is generated from the legacy RAML. A REST adapter calls the existing JAX-RS resources, so their parameter handling, response strategies and error bodies are the framework's. Context root `/listing-service`. |
| Filters                                | **BUILT**   | Trailing-slash handling, tracing, `ActionHeaderFilter` (gives the authorisation filter the framework's action name), `cp-auth-rules-filter` with listing's Drools rules, audit filter.                                                                                                                                                      |
| Command handlers                       | **BUILT**   | Existing classes. A command sent to `listing.handler.command` is dispatched in process, inside a transaction.                                                                                                                                                                                                                               |
| Aggregates                             | **BUILT**   | Existing classes. `ViewStoreAggregateService` rebuilds them from the viewstore (§5).                                                                                                                                                                                                                                                        |
| Event listeners                        | **BUILT**   | Existing classes. `ViewStoreEventSource` runs them on each appended event, in the command's transaction.                                                                                                                                                                                                                                    |
| Event processors                       | **BUILT**   | Existing classes, fed by Spring JMS durable shared subscriptions with WildFly's names and selectors: `listing.event.processor.listing.event` and `listing.event.processor.public.event`.                                                                                                                                                    |
| Stream position, `event_outbox`, relay | **BUILT** | `framework/event-store-relay`, wired by `EventStoreRelayConfiguration`. Keeps the event store complete for rollback and MI, and publishes `listing.event` from it: after the `event_log` row exists, in `event_number` order, with each event's position (§6). |

## 4. How a request and an event flow

### 4.1 A command

**In the command's transaction**

1.  The filters run. `ActionHeaderFilter` looks up the framework's action for the path and media type, and the authorisation filter decides on it.
2.  `CommandApiController` opens the transaction and hands the request to the existing command API handler.
3.  The handler sends the command to `listing.handler.command`; that destination is dispatched in process to the existing command handler.
4.  The command handler asks for its aggregate. `ViewStoreAggregateService` rebuilds it from the viewstore and `viewstore_supplement`.
5.  The aggregate's method returns events. `ViewStoreEventSource.append` stamps each with the stream id and source `listing`, updates `viewstore_supplement`, and runs the event listener, which writes the viewstore.
6.  Each event takes its stream position from `stream_status` and is written to `event_outbox`.

**After commit**

7.  The API answers 202. The viewstore is already current.
8.  The relay writes the events to `event_stream` and `event_log` and numbers them.
9.  The relay publishes them on `listing.event`, in `event_number` order and with their position, as WildFly's event store did, then deletes the outbox rows.

The relay runs on its own background thread, which the commit wakes (D33), so the API may answer before steps 8 and 9 are done, as on WildFly, whose publishing was also asynchronous. With `LISTING_WILDFLY_ROLLBACK_SUPPORT=false`, steps 6, 8 and 9 are replaced by one: the command thread publishes the events straight after commit, without a position and without an event-store row.

**Failure.** If the command handler throws, the transaction rolls back and the API answers 500. Nothing was written to the viewstore or the outbox, and nothing is published.

### 4.2 A query

`QueryApiController` runs in a read-only transaction and calls the existing query resource and view. Responses are the framework's: 200 with the payload and a `CPPID` header, 404 when the view returns nothing. No `_metadata` envelope, as on WildFly.

### 4.3 Listing's own events

The private-event processors receive listing's events from the `listing.event.processor.listing.event` subscription, each message in its own transaction, and do what they did on WildFly: publish `public.*` events, send commands, call other services. The event listener's old subscription, `listing.event.listener.listing.event`, is deleted at start-up when nothing consumes it, because the listener now runs in the command transaction.

The subscription has 15 concurrent consumers, as WildFly's generated MDB did (`maxSession` defaults to 15 for every subscription), so the processors never depended on the order of the topic. Listeners do, per stream: they order events by `position_in_stream`, buffer one that arrives early, and fill a gap from `event_log`. MI's listener is one: it subscribes to `listing.event` with no selector and receives every listing event. That is why, with the relay, a message reaches the topic only after its `event_log` row exists (§6).

### 4.4 Events from other contexts

The public-event processors receive from `listing.event.processor.public.event` (15 concurrent consumers, as WildFly's MDB) and turn events into listing commands, which then follow 3.1 from step 3.

## 5. Aggregates rebuilt from the viewstore

Each aggregate is fed, through its own unchanged `apply` methods, events built from the viewstore rows that record its state. The aggregate then decides exactly as it did on WildFly.

| Aggregate                          | Rebuilt from                                                                                                                                                                                                                                                                         | Known differences (the viewstore is taken as the state)                                                                                                                                                  |
| ---------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `Hearing`                          | `HearingListed` from `hearing.properties`, then judiciary, video link or public list note, non-default days with a court schedule, resulted status. Deleted and duplicate hearings from a tombstone in `viewstore_supplement`; offences added after listing are re-added by `OffenceAdded`. | A few fields are approximations or lossy (unallocated listed cases, application offence ids, court room after unallocation, cancelled days). Several are more current than the aggregate's own copy was. |
| `Case`, `Application`              | One event per `listed_cases` or `court_applications` row                                                                                                                                                                                                                             | Deleted hearings no longer appear in the list.                                                                                                                                                           |
| `ListingNote`                      | `CreatedListingNote` when the `notes` row exists                                                                                                                                                                                                                                     | A second note for the same room and date, which the listener never stored, is now treated as absent.                                                                                                     |
| `PublishCourtListRequestAggregate` | Week-commencing flag from `viewstore_supplement`                                                                                                                                                                                                                                            | None                                                                                                                                                                                                     |
| `SeedHearingAggregate`             | Its next-hearing maps from `viewstore_supplement`, replayed through its own events                                                                                                                                                                                                          | None                                                                                                                                                                                                     |

### `viewstore_supplement`

Called `command_state` until 2026-12-03; renamed because it does not hold commands.

**`viewstore_supplement` is not another event log.** It does not record commands or events, and it is not an event store. It bridges the gap between what an aggregate holds and what the viewstore holds: the few pieces of aggregate state that the rest of the viewstore cannot give back. Everything else an aggregate needs comes from the normal viewstore tables (the table above).

**What it is for.** There are two kinds of gap:

1.  **State no event listener ever stores.** The aggregate keeps it in memory on WildFly, but no viewstore table has it:
    - `Hearing`: the offences added by `OffenceAdded` (`newOffences`).
    - `SeedHearingAggregate`: its next-hearing maps (seeded and existing hearings per day, previous and current hearing ids).
    - `PublishCourtListRequestAggregate`: `weekCommencing`.
2.  **State the viewstore had, then deleted.** Five events (`hearing-marked-as-duplicate`, `allocated-hearing-deleted`, `unallocated-hearing-deleted`, `hearing-deleted`, `court-application-hearing-deleted`) make the listener hard-delete the `hearing` row, but the `Hearing` aggregate still remembers the hearing and that it was deleted or is a duplicate. A tombstone keeps the hearing's last `properties` and the flag the aggregate sets (`duplicate` for the first three, `deleted` for `hearing-deleted`, none for `court-application-hearing-deleted`), so a later command on that hearing sees the aggregate WildFly would have rebuilt.

It holds only the fields that command handling reads (those that affect a decision or an emitted event), not a copy of the whole aggregate. Each `case` in `ViewstoreSupplementProjector` names the aggregate `apply` method it mirrors.

**Current state, not history.** The history stays in the events (`listing.event`, and `event_log` while WildFly rollback support is on, §6). `viewstore_supplement` holds the current state only:

- One row per stream and aggregate type. Most commands and events never touch it: only the commands in the table below update it.
- Every write is an upsert (`insert … on conflict (stream_id, aggregate) do update set state = excluded.state`). The row's JSON is read, changed and written back whole; earlier versions are not kept.
- Rows are never deleted. A deleted hearing keeps its row on purpose, because the tombstone is what rebuilds its aggregate. Entries inside a row can be removed: for example, `offence-deleted` takes an offence out of `newOffences`. So the table only grows, by about one row per hearing that hit one of those events, plus one per seed and per publish request.

**Which commands update it.** A command updates `viewstore_supplement` only through the events it emits. These are all the events `ViewstoreSupplementProjector` handles, the commands that emit them (traced from each `@Handles` method to the aggregate method that builds the event), and what changes. Every other command leaves `viewstore_supplement` alone.

| Event | Commands that emit it | Change in `viewstore_supplement` |
| --- | --- | --- |
| `listing.events.hearing-marked-as-duplicate` | `listing.command.mark-hearing-as-duplicate`, `listing.command.mark-hearing-as-duplicate-for-case`, `listing.command.mark-unallocated-hearing-as-duplicate` | `Hearing`: tombstone, `duplicate: true` |
| `listing.events.allocated-hearing-deleted`, `listing.events.unallocated-hearing-deleted` | `listing.command.delete-seeded-hearing` | `Hearing`: tombstone, `duplicate: true` (the aggregate's own flag for these) |
| `listing.events.hearing-deleted` | `listing.command.mark-hearing-as-deleted` | `Hearing`: tombstone, `deleted: true` (only on the stream of the hearing being deleted) |
| `listing.events.court-application-hearing-deleted` | `listing.command.delete-court-application-hearing` | `Hearing`: tombstone, no flag (the aggregate stays live; only the row goes) |
| `listing.events.offence-added` | `listing.command.add-offences-for-hearing` | `Hearing`: offence added to `newOffences` |
| `listing.events.offence-deleted` | `listing.command.delete-offences-for-hearing` | `Hearing`: offence removed from `newOffences` |
| `listing.events.hearing-listed`, `listing.events.hearing-allocated-for-listing-v2` | `hearing-listed`: `listing.command.list-court-hearing-enriched`, `listing.command.list-unscheduled-court-hearing-enriched`, `listing.command.list-next-hearing`, `listing.command.list-unscheduled-next-hearing`. `hearing-allocated-for-listing-v2`: `listing.command.list-court-hearing-enriched`, `listing.command.list-next-hearing`, `listing.command.update-hearing-for-listing-enriched`, `listing.command.update-hearings-for-listing-enriched`, `listing.command.change-court-room-for-multiday-hearing-enriched`, `listing.command.change-judiciary-for-hearings`, `listing.command.move-hearing-to-past-date-enriched`, `listing.command.sequence-hearings` | `Hearing`: `newOffences` emptied, as the aggregate rebuilds its offence ids. Written only when `newOffences` is not already empty, so in practice only after an `offence-added` |
| `listing.events.hearing-allocated-for-listing` (version 1) | None: no command emits it any more. It is handled for older streams, in the catch-up and the cutover backfill | as above |
| `listing.event.publish-court-list-requested` | `listing.command.publish-court-list`, `listing.command.publish-court-lists-for-crown-courts` (one request per crown court centre) | `PublishCourtListRequestAggregate`: `weekCommencing` |
| `listing.events.next-hearing-requested` | `listing.command.list-next-hearings-enriched-v2` | `SeedHearingAggregate`: hearing added to `seeded` for its day |
| `listing.events.unscheduled-next-hearing-requested` | `listing.command.list-unscheduled-next-hearings-enriched` | `SeedHearingAggregate`: hearing added to `seeded` for its day |
| `listing.events.update-existing-hearing-requested` | `listing.command.update-existing-hearing` | `SeedHearingAggregate`: hearing added to `existing` for its day |
| `listing.events.delete-next-hearing-requested` | `listing.command.delete-next-hearings`, `listing.command.delete-previous-hearings-and-create-next-hearing`, `listing.command.list-next-hearings-enriched-v2` | `SeedHearingAggregate`: the day removed from `seeded`; `previous`/`current` updated |
| `listing.events.remove-offences-from-existing-hearing-requested` | `listing.command.delete-next-hearings`, `listing.command.delete-previous-hearings-and-create-next-hearing` | `SeedHearingAggregate`: `previous`/`current` updated |
| `listing.events.next-hearing-replaced` | `listing.command.list-next-hearings-enriched-v2`, `listing.command.list-unscheduled-next-hearings-enriched` | `SeedHearingAggregate`: new hearing id added to `current` |

**Who reads and writes it.** `ViewstoreSupplementProjector` writes it in the command's transaction, before the event listener runs. The start-up catch-up writes it too, for events applied while WildFly ran (§6). `ViewStoreAggregateService` reads it when it rebuilds an aggregate. No query reads it.

    viewstore_supplement (stream_id uuid, aggregate varchar(100), state jsonb, primary key (stream_id, aggregate))
    
    Hearing                           {"properties": {…}, "duplicate": true, "deleted": true,
                                       "newOffences": [{"caseId", "defendantId", "offenceId"}]}
    PublishCourtListRequestAggregate  {"weekCommencing": true}
    SeedHearingAggregate              {"seeded": {day: [hearingId]}, "existing": {day: [hearingId]},
                                       "previous": [hearingId], "current": [hearingId], "seedingHearingId": …}

**Cutover backfill needed.** `viewstore_supplement` starts empty. Before go-live it must be filled once from the existing event store. Without it, hearings deleted before cutover could be relisted and pending next-hearing replacements would be lost.

## 6. Event store and rollback to WildFly

WildFly rebuilds aggregates by replaying `event_log`. If Spring Boot left it untouched, WildFly would come back to an event store frozen at cutover: records created since would look missing, and records changed since would be decided on old state. So Spring Boot writes the event store exactly as WildFly's command side and its event-numbering job would, and publishes `listing.event` from it as WildFly's publisher did. Aggregates never read it.

1.  **Command transaction (viewstore database).** Each event takes its `position_in_stream` from the listener's `stream_status` row for that stream (locked, plus one) and is written to `event_outbox`. The lock also orders concurrent commands on the same stream. Nothing is sent to JMS.
2.  **Relay, on its own thread, woken by the commit** (D33). Takes advisory lock 42 and holds it to the end of the batch. Writes `event_stream` and `event_log` rows with those positions, in outbox order. Assigns `event_number` and `previous_event_number` as the framework's numbering job does: `MAX(event_number) + 1`. Marks the events published and leaves `publish_queue` empty, because the relay publishes them itself. Commits the event store, then publishes each event on `listing.event` in `event_number` order with its position, deletes the outbox rows and releases the lock.
3.  **Leftovers.** A poller runs the same steps for anything left after a crash; a graceful shutdown empties the outbox before exit.
4.  **Rollback.** Deploy the old WAR. WildFly finds a complete `event_log`, listener positions that match it, nothing unnumbered and nothing queued, so nothing is applied or published twice.

**Why the relay publishes.** On WildFly an event reaches `listing.event` only after its `event_log` row is numbered: the numbering job queues rows in `publish_queue` in `event_number` order, and the publisher takes them one at a time (`ORDER BY date_queued … FOR UPDATE SKIP LOCKED`). Listeners that see a gap in a stream fill it from `event_log`, so the row must already be there when the message arrives. Publishing from the command thread straight after commit could put the topic ahead of `event_log`. Publishing from the relay, after the event-store commit, keeps both of WildFly's properties: the topic follows `event_number` order, and `event_log` is never behind it.

| Number or order                         | Assigned by WildFly                                         | Assigned by Spring Boot                                                                                                |
| --------------------------------------- | ----------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------- |
| `event_log.position_in_stream`          | Command side: aggregate version plus one                    | Locked `stream_status` row, in the command transaction. Contiguous per stream; the relay only copies it.               |
| `event_stream.position_in_stream`       | Database default on insert                                  | Same statement, database default                                                                                       |
| `event_number`, `previous_event_number` | Background job: advisory lock 42, `MAX + 1`                 | Same statements in the relay, under the same lock; marked published, not queued                                        |
| Order on `listing.event`                | Publisher drains `publish_queue` one row at a time, per pod | Relay publishes after the event-store commit, in `event_number` order, while holding lock 42, so pods never interleave |
| `event_sequence_seq`                    | Only in compatibility mode, which is off                    | Not touched; `event_number` always written explicitly                                                                  |

### Tables in `listingeventstore`

Checked read-only on STE 07 on 2026-11-30 (structure, counts and settings only): 30 changesets applied, 95 events, no triggers. Spring Boot keeps **two tables in sync, `event_log` and `event_stream`**. It leaves the other four as WildFly leaves them between runs.

| Table               | STE 07                                         | WildFly 17.104                                                      | Spring Boot                                                                                                                                                                                           |
| ------------------- | ---------------------------------------------- | ------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `event_log`         | 95 rows, all numbered, published and `HEALTHY` | One row per event                                                   | **Kept in sync** by the relay, one row per event (below)                                                                                                                                              |
| `event_stream`      | 38 rows, all active                            | One row per stream                                                  | **Kept in sync** by the relay, one row per new stream (below)                                                                                                                                         |
| `publish_queue`     | 0 rows                                         | Holds events between numbering and publishing; drained in seconds   | Left empty. The relay publishes itself, so WildFly has nothing to send again after a rollback.                                                                                                        |
| `pre_publish_queue` | 0 rows                                         | Not used by 17.104; filled by a trigger in older framework versions | Not touched                                                                                                                                                                                           |
| `published_event`   | 0 rows                                         | Written only in compatibility mode, which is off                    | Not touched, provided production's setting is also off (§10)                                                                                                                                           |
| `snapshot`          | 0 rows                                         | Optional cache of serialised aggregates                             | Not touched. After a rollback WildFly loads the latest snapshot and replays the `event_log` rows after it; Spring Boot's rows continue each stream, so an older snapshot still gives the right state. |

#### Kept in sync: `event_log`

One row per event, written with the framework's own insert statement apart from the last four values. Each value is set as follows.

| Column                  | WildFly writes                                                                                                                              | The relay writes                                                                                                                                                                |
| ----------------------- | ------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `id`                    | The event's metadata id                                                                                                                     | The same                                                                                                                                                                        |
| `stream_id`             | The aggregate's stream id                                                                                                                   | The same                                                                                                                                                                        |
| `position_in_stream`    | Aggregate version plus one                                                                                                                  | The position taken from `stream_status` in the command transaction, carried in `event_outbox`                                                                                   |
| `name`                  | The event name, e.g. `listing.events.hearing-listed`                                                                                        | The same                                                                                                                                                                        |
| `payload`               | The payload as JSON text                                                                                                                    | The same                                                                                                                                                                        |
| `metadata`              | The event's metadata as JSON text (id, name, createdAt, stream id and position, source `listing`, user, causation), *without* event numbers | The same, written by the converter already ported into `listing-domain-common`. The rollback rehearsal proves WildFly reads it.                                                 |
| `date_created`          | The metadata's `createdAt`                                                                                                                  | The same                                                                                                                                                                        |
| `event_number`          | `NULL`, then `MAX + 1` by the numbering job                                                                                                 | `MAX + 1` under lock 42, at insert. Always written explicitly: the column's default, `nextval('event_sequence_seq')`, has never been used (STE 07: `last_value` 1, not called). |
| `previous_event_number` | `NULL`, then the number before it                                                                                                           | The number before it                                                                                                                                                            |
| `is_published`          | `false`, later `true`                                                                                                                       | `true`                                                                                                                                                                          |
| `event_status`          | Column default `'HEALTHY'`                                                                                                                  | `'HEALTHY'`, written explicitly: MI's catch-up reads only `HEALTHY` rows                                                                                                        |

  - **Insert:** `INSERT … ON CONFLICT (id) DO NOTHING`. A number is taken only when a row is actually inserted, so a batch that is retried after a crash uses no numbers twice.
  - **Guard:** `event_log` is unique on (`stream_id`, `position_in_stream`). If a different event already holds a position, the insert fails and the relay stops and reports it, because the two stores have diverged.
  - **The published message** carries the stored metadata plus `eventNumber` and `previousEventNumber`, which WildFly's publisher adds at the same point (`LinkedJsonEnvelopeCreator`, `MetadataEventNumberUpdater`).

#### Kept in sync: `event_stream`

One row per stream, written with the framework's own statement, unchanged:

    INSERT INTO event_stream (stream_id, date_created, active) VALUES (?, ?, true) ON CONFLICT DO NOTHING

| Column               | WildFly and the relay write                                                                                                                                                                                                                         |
| -------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `stream_id`          | The aggregate's stream id (primary key)                                                                                                                                                                                                             |
| `position_in_stream` | Not written: the database default, `nextval('event_stream_seq')`, a global and unique order of streams. Every insert attempt takes a value even when the row exists (STE 07: 940 for 38 rows), on WildFly as with the relay; the gaps are harmless. |
| `active`             | `true`. MI's catch-up joins `event_log` to `event_stream` and reads only active streams.                                                                                                                                                            |
| `date_created`       | Time of the first event in the stream                                                                                                                                                                                                               |

**Triggers must stay absent.** The database still has two functions from old Liquibase scripts, `update_publish_queue()` and `update_pre_publish_queue()`. Called from a trigger on `event_log`, each would queue every inserted row. On STE 07 no trigger calls them, so a row the relay writes is not queued. Production's event store has the same schema as STE 07 (confirmed by the owner, 2026-12-01), so it has no such trigger either. If an environment still had one, WildFly would publish every relay-written event again after a rollback; the relay's start-up guard refuses to run there.

**Checked on STE 02, 12 and 24:** `event.publishing.add.event.to.published.event.table.on.publish = false`. On STE 24, `event_sequence_seq` was never called while `max(event_number)` is 3, and `published_event` is empty. Production too: `cpp-aks-deploy` sets it to `"false"` in the base `listing-service_values.yaml.j2` (lines 209-212), which every environment inherits and none overrides (checked 2026-12-01). The framework's default is `true`, so the setting must stay.

  - **Lock 42:** a Postgres advisory lock, a number the application agrees to lock; Postgres attaches no meaning to it. 42 is the framework's own key (`EventNumberLinker.ADVISORY_LOCK_KEY`). Using the same key makes the relay and a WildFly numbering job take turns if both ever run against the event store. Advisory locks are per database, so other contexts' event stores are unaffected.
  - **Several pods:** every pod runs a relay against the same two databases. Each batch holds lock 42 from before it reads the outbox and `MAX(event_number)` until it has published and deleted those outbox rows, so relays on all pods take turns: no event is copied, numbered or published twice in normal running, numbers stay contiguous, and positions stay contiguous per stream (the `stream_status` row lock serialises commands on a stream across pods). A run keeps the lock from its first batch until the outbox is empty. Only the relay thread takes it; request threads never wait for it (D33). The start-up catch-up takes the same lock, so pods starting together catch up one after another; the first start's backfill (watermark 0) can be long, so the readiness probe must allow for it. Proved by `EventStoreRelayTest.severalPodsRelayingTheSameOutboxNeverDuplicateAndKeepNumbersContiguous` (4 relays, 8 writers, 200 events).
  - **Session lock needs a real connection:** the relay holds lock 42 across the event-store commit and the publishing, so it needs one connection for the whole batch. Behind a transaction-pooling proxy such as PgBouncer that is not guaranteed; the fallback is to publish before the commit inside one transaction, accepting that a failed commit leaves a published event with no row.
  - **Delivery is at least once:** a crash after publishing and before deleting the outbox rows makes the relay process them again. Rows already in `event_log` are skipped by id and take no new number, but the events are published again. Who receives the copy (checked 2026-12-01):
    - listing's event listener: never, it runs in the command transaction and does not consume `listing.event`;
    - mi-reportdata: drops it by position (its component is an event listener; framework 17.103);
    - listing's private-event processor: has no position check, on WildFly either, and every one of its ~70 handlers sends something (commands, public events, the XHIBIT export). It now skips the copy by event id (D28, `event_relay_processed`, ids kept for `LISTING_PRIVATE_EVENT_PROCESSED_RETENTION`, default one day). No other repository subscribes to `listing.event`.
  - **Why an outbox:** the viewstore and the event store are separate databases. Writing both in one transaction would need XA, which Postgres deployments normally do not enable. The outbox keeps the command transaction local and loses nothing in a crash.
  - **Cutover:** positions continue correctly only if each stream's `stream_status` position equals its `MAX(position_in_stream)` in `event_log`. The cutover aligns `stream_status` from `event_log` rather than assuming it.
  - **Runbook:** after an unclean stop of Spring Boot, check that `event_outbox` is empty before starting WildFly; if not, start Spring Boot once so it copies and publishes the rows. Never run the Jenkins `jmx_job` `CATCHUP` (above all with `RECREATE_VIEWSTORE`), or any selective catch-up, against listing once Spring Boot is live: it rebuilds the viewstore from `event_log`, which holds only what the relay copied, and with rollback support off holds nothing new at all.
  - **Side effect:** MI gets the same stream it got from WildFly: every listing event on `listing.event`, with its position, after its `event_log` row.
  - **Gate:** `tools/it/rollback-rehearsal.sh` switches Spring Boot → WildFly WAR → Spring Boot → WildFly WAR on the same data with no step other than the deploys, using listing-note commands (an edit only succeeds if the runtime rebuilt the note from the other runtime's events). After each switch it checks that `event_log` has no unnumbered or queued events, that event numbers have no gaps and that every stream's positions are contiguous. **Passed 2026-12-01** with the base branch's WAR (`17.104.35-ras-SNAPSHOT`): WildFly edited a note Spring Boot created; Spring Boot's catch-up applied WildFly's events (2 each time) and carried on at the next positions.

### Going back and forth between Spring Boot and WildFly

The aim is that each switch, in either direction, is a plain deploy and can be repeated as often as needed. Never run both at once. Moving to Spring Boot is one in-place `helm upgrade` of release `listing-service` that deletes WildFly's Deployment, so WildFly stops while Spring Boot starts (D30). Going back is two releases, the Spring Boot one deleted and `listingwf-service` installed: scale `listing-service-springboot-app` to zero first, or check in the pipeline's dry-run plan that the delete comes before the install (§8).

| Switch                    | What the arriving runtime finds                                                                                                                                                                                       | What makes it safe                                                                                                                                                                                                                                                                                                                                             |
| ------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Spring Boot → WildFly** | A complete, numbered `event_log`; empty queues; `stream_status` current for every stream                                                                                                                              | Graceful shutdown empties `event_outbox` (runbook check after an unclean stop). Besides `position`, the relay keeps `stream_status`'s `latest_known_position` and `is_up_to_date` as WildFly's listener would. WildFly recreates its listener subscription, starting empty, which is correct because Spring Boot already applied every event to the viewstore. |
| **WildFly → Spring Boot** | Everything WildFly did since Spring Boot last ran: events in `event_log` that `viewstore_supplement` has not seen; possibly rows WildFly had not yet numbered or published; possibly events its listener had not yet applied | The **re-entry catch-up**, run at start-up before the service reports ready (below)                                                                                                                                                                                                                                                                            |

#### Re-entry catch-up at Spring Boot start-up

Spring Boot keeps a watermark in the viewstore: the highest `event_number` it has handled. The relay advances it in the same viewstore transaction that deletes the outbox rows. On start, before reporting ready, it:

1.  **Finishes WildFly's unfinished work.** Under lock 42 it numbers any `event_log` rows still unnumbered, with the linker's own statements. It publishes and deletes any rows left in `publish_queue`, in queue order. Events already published once may be published again, the same at-least-once delivery as WildFly.
2.  **Applies what WildFly wrote since the watermark.** It reads those `event_log` rows in `event_number` order and runs `ViewstoreSupplementProjector` on each event, so `viewstore_supplement` is current. Where an event's position is the stream's `stream_status` position plus one, it also runs the event listener and advances `stream_status`, as WildFly's own catch-up would. This covers events WildFly's listener never got to, including after a hard stop of WildFly.
3.  **Then** moves the watermark to `MAX(event_number)`, deletes the obsolete listener subscription (whatever is left in it is already covered by step 2) and reports ready.

This is the only time Spring Boot reads `event_log`. Aggregates still never do. The one-off `viewstore_supplement` backfill at the first cutover (§5) is the same catch-up starting from watermark 0.

The catch-up runs **before** the relay copies this pod's own outbox leftovers: relaying them first would number them after WildFly's events and move the watermark past those events. A watermark beyond `MAX(event_number)` means `event_log` was emptied (test stacks do this between tests); the catch-up moves it back, with a warning. The relay sets the watermark under lock 42, where numbers are assigned in increasing order.

**The rollback window.** Rollback is safe only while both builds have the same event types and payloads, the same viewstore schema and the same subscriptions (names and selectors). The old WAR cannot replay an event type it does not know. A durable subscription whose selector differs is dropped and recreated, losing the messages waiting in it. So the rollback window ends with the first Spring-Boot-only change to any of these. Until then, every such change must go into the WAR as well, or be held back. Ending the window is a decision for the owner to take and announce, and it is made by setting `LISTING_WILDFLY_ROLLBACK_SUPPORT` to `false` (below).

#### The rollback-support setting: `LISTING_WILDFLY_ROLLBACK_SUPPORT`

One setting switches everything in this section on or off. It is `true` by default and for the first production deployment. It is set to `false` once Spring Boot is judged stable, and doing so ends the rollback window. It is not the framework's "compatibility mode" (`event.publishing.add.event.to.published.event.table.on.publish`) mentioned above.

|                                                                   | `true`: first production deployment                                                            | `false`: once Spring Boot is stable                                                                                                                                 |
| ----------------------------------------------------------------- | ---------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Stream position and `event_outbox` row in the command transaction | Written                                                                                        | Not written                                                                                                                                                         |
| `event_log`, `event_stream`                                       | Kept in sync by the relay                                                                      | No longer written                                                                                                                                                   |
| Who publishes `listing.event`                                     | The relay: after the `event_log` row, in `event_number` order, with position and event numbers | The command thread, straight after commit, with no position (as the current build does). The private-event processors are unaffected; they never depended on order. |
| Re-entry catch-up at start-up                                     | Runs                                                                                           | Does not run                                                                                                                                                        |
| Rollback to WildFly                                               | A plain deploy, repeatable                                                                     | Not possible                                                                                                                                                        |
| MI                                                                | Unchanged: topic plus `event_log`                                                              | Must already get listing data another way                                                                                                                           |

  - **Turning it off is one-way.** On the first start with `false`, Spring Boot copies and publishes whatever is left in `event_outbox`, then records in the viewstore the `event_number` at which sync stopped. From then on `event_log` is missing events, and turning the setting back on would not fill the gap. So a later start with `true` is refused, with a message naming that number.
  - **Condition for turning it off:**
      - The owner judges Spring Boot stable.
      - MI no longer reads listing's events from `listing.event` positions or from `event_log`, for example because it uses the query endpoint chosen on 2026-11-28.
      - MI's datasource pointing at `listingeventstore` has been removed from `cpp-aks-deploy`.
    Until then, turning it off would stall MI's view of listing: every gap would wait for `event_log` rows that never arrive.
  - **Afterwards** `listingeventstore` is no longer written, and it can be retired once nothing reads it. `event_outbox` stays empty and can be dropped in a later changeset.

## 7. Databases

| Database            | Role                                                                                                                                                                                    | Schema changes                                                                                                                                   |
| ------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------ |
| `listingviewstore`  | Source of truth. Read and written by Spring Boot.                                                                                                                                       | Existing Liquibase changesets, plus `028` `viewstore_supplement`, and the relay's `event_outbox`, `event_relay_state` (watermark, sync-stopped marker) and `event_relay_processed` (event ids the processor has handled, D28); changelog in `framework/event-store-relay`. WildFly ignores all four. Not the framework's own `processed_event` table, which WildFly's catch-up uses. `stream_status` is the framework's own table and must already exist (WildFly's viewstore Liquibase job). |
| `listingeventstore` | Written by the relay, which reads nothing from it but `MAX(event_number)` and the ids it may already have copied. Aggregates never read it. Read by WildFly after a rollback and by MI. | None                                                                                                                                             |

## 8. Configuration

| Setting                                                                    | Notes                                                                                                                                                                                                        |
| -------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `LISTING_DATASOURCE_URL`, `_USERNAME`, `_PASSWORD`, `LISTING_DB_POOL_SIZE` | The viewstore. A second datasource for the event store comes with the relay; it must be a direct or session-pooled connection, because the relay holds a session-level advisory lock (§6).                   |
| `LISTING_JMS_BROKER_URL`                                                   | Must include `enable1xPrefixes=true`: CPP's broker keeps WildFly's `jms.topic.*` and `jms.queue.*` address names.                                                                                            |
| `LISTING_JMS_QUEUES`                                                       | Destinations that are queues, not topics: `listing.handler.command,listing.controller.command`.                                                                                                              |
| `LISTING_ARTEMIS_*`, `LISTING_JMS_*`                                       | Broker hosts, TLS and credentials; reconnect, timeouts, sender session cache (default 32), public-event concurrency (default 15).                                                                            |
| `LISTING_AUTHZ_ENABLED`                                                    | Access control. Default `false`; must be `true` in every real environment.                                                                                                                                   |
| `LISTING_HTTP_AUDIT_ENABLED`, `LISTING_AUDIT_ENABLED`                      | Audit. Enable per environment at cutover. The audit library's own connection factory, JMS template and `ObjectMapper` are kept for the library only (`AuditFilterConfig`, §14); listing's messaging keeps `LISTING_JMS_*`. |
| `LISTING_BASE_URL`                                                         | Where access control asks usersgroups for the caller's groups.                                                                                                                                               |
| `LISTING_CLIENTS_HOST`, `LISTING_CLIENTS_PORT`                             | Where the generated clients call other contexts: `http://<host>:<port>/<context>/...`. Default `localhost:8080`, as on WildFly. In AKS the stack's internal host on 8080 (D31).                              |
| `LISTING_SYSTEM_USER_ID`                                                   | Listing's system user, for calls it makes as itself (as courtscheduler).                                                                                                                                     |
| `LISTING_LIQUIBASE_ENABLED`                                                | Runs the viewstore changesets at start-up (default `true`); `false` keeps Liquibase as a separate job, as on WildFly.                                                                                        |
| `LISTING_WILDFLY_ROLLBACK_SUPPORT` | Default `true`: keeps the event store in sync and the relay publishing, so rollback to WildFly is a plain deploy. `false` ends the rollback window, one-way; only once MI is off listing's event store (§6). |
| `LISTING_EVENTSTORE_DATASOURCE_URL`, `_USERNAME`, `_PASSWORD`, `LISTING_EVENTSTORE_DB_POOL_SIZE` | The event store (`listingeventstore`). Direct or session-pooled connection only. Not connected while rollback support is off and the outbox is empty. |
| `LISTING_RELAY_BATCH_SIZE`, `LISTING_RELAY_POLL_INTERVAL` | Events per batch (500), poller for crash leftovers (5s). The relay always runs on its own thread (D33); `LISTING_RELAY_INLINE` is gone. |
| `LISTING_PRIVATE_EVENT_PROCESSED_RETENTION` | How long the processor keeps the ids of events it handled, to skip a copy (D28). ISO-8601 duration, default `P1D`. |

### Deployment (`cpp-aks-deploy`)

Checked 2026-12-01 against `cpp-aks-deploy` main (`bc9102d1`), `cpp-helm-chart` and `cpp-flux-config` main, and
read-only on STE 46. Today listing is helmsman app `listing-service` on chart `install/wildfly-app`
(RollingUpdate, production 25 to 40 pods, probes on `/listing-service/internal/metrics/ping`). On STE 46 it is that
helmsman release; listing is not in Flux (courtscheduler's Spring Boot release is, on STE).

**How listing switches runtime (D30): courtscheduler's route.** `cpp-aks-deploy` already switches
listingcourtscheduler between WildFly and Spring Boot by image tag, and listing reuses it:

  - Two helmsman apps on one tag, `$listing_service_image_tag`: `listing-service` (chart `springboot-app`,
    release `listing-service`) and `wf-listing-service` (chart `wildfly-app`, release `listingwf-service`).
  - `image_tag_config.yaml` picks one: a tag containing `jdk17` (WildFly images are tagged like
    `26.1.3.Finaljdk17_261126_17.104.25`) enables the WildFly app, any other tag the Spring Boot app
    (`hmcts/cpp-context-listing-service`, tagged `<version>[-<team>]-<commit>_<datetime>` by `ci-build-publish.yml`).
    Helmsman deletes the release that is switched off.
  - **Moving to Spring Boot** is one in-place `helm upgrade` of release `listing-service`, which swaps the chart: the
    WildFly Deployment is deleted, not rolled, so its pods stop while the Spring Boot pod starts. No `Recreate` needed.
  - **Going back** deletes release `listing-service` and installs `listingwf-service`; scale
    `listing-service-springboot-app` to zero first unless the dry-run plan shows the delete first.
  - **Side effect:** in every environment, the first deploy after the patch with a WildFly tag moves WildFly from
    release `listing-service` to `listingwf-service` (a delete and an install, as courtscheduler went through).
  - Spring Boot values exist for STE only; `helmsman_set_default_variables.sh` refuses a Spring Boot listing tag in
    any other environment, because helmsman would otherwise deploy it with the base values alone.

**The patch** (not raised; nothing committed or pushed): `build/aks-deploy/listing-springboot-ste.patch` in this
repository, against `cpp-aks-deploy` `bc9102d1`, applies with `git apply`. It:

  - splits `[apps.listing-service]` in `helmsman.toml` as above and adds the route to `image_tag_config.yaml`;
  - renames the 17 WildFly values files to `wf-listing-service_values.yaml.j2` (content unchanged) and adds Spring
    Boot `listing-service_values.yaml.j2` (base: port 4550, actuator probes, listing's ten prefixes rewritten to
    `/listing-service`, `LISTING_JMS_QUEUES`, authz on, rollback support on, oversize 2097152) and
    `ste/listing-service_values.yaml.j2` (below);
  - adds `listing-service-springboot-app` and `listingwf-service-wildfly-app` to `istio-core-policies.yaml.j2`, which
    lists `listing-service-wildfly-app`;
  - adds `migrations/listing.yml` for the Vault → Key Vault migration pipeline: `listing_password` →
    `cp-steccm01-listing-datasource-password`, `system_users_listing_password` → `LISTING-SYSTEM-USER-ID`,
    `ftps_librahttp_password` → `ftps-librahttp-password`. Same values in both stores matter: the Spring Boot chart's
    db job sets the `listing` role's password from Key Vault on every deploy, the WildFly one from Vault;
  - makes `refresh_istio_mesh_routes.sh` also re-render `istio-config` when a route of `routing-mesh-internal`
    leads to a Service that is gone. That route list is copied from the contexts' VirtualServices when
    `istio-config` is applied; after the switch listing's prefixes are still there but lead to
    `listing-service-wildfly-app`, which the existing missing-prefix check does not notice.

Checked: the route picks the right app for both tag styles with the pipeline's own script; the STE values render and
`helm template` with `springboot-app` main gives one pod on 4550, the probes, the ten prefixes, the Key Vault
variables; the migration config passes the migration script's validation; the guard stops a Spring Boot tag on SIT.

**STE 46, read-only check (2026-12-03, namespace `ns-ste-ccm-46`):**

  - Listing is helm release `listing-service` (chart `wildfly-app-0.25.6`), image
    `hmcts/listing-service:26.1.3.Finaljdk17_261126_17.104.25`, one pod at 1.5 to 2 GiB: as the patch assumes.
  - courtscheduler already runs Spring Boot there (release `listingcourtscheduler-service`), reading Key Vault
    `KV-STE-CCM-01` through the shared managed identity, as the patch wires listing.
  - WildFly's settings there: event-publishing compatibility mode off, oversize threshold 2097152, as the Spring Boot
    values. `egress-localhost-bind` selects WildFly pods only and the `steccm46-internal…` mesh entry exists, so
    `LISTING_CLIENTS_HOST` (D31) has its target.
  - Rollback stays possible to the WAR running there: since `17.104.25` the viewstore changes are additive only
    (changeset 028 and the relay's changelog, which WildFly ignores) and the event schemas WildFly reads are
    unchanged.
  - **Not checked yet:** the databases (queueing triggers on `event_log`, `stream_status`, the size of `event_log`
    for the first start's backfill, nothing unnumbered or queued): they need a port-forward and the read-only
    `pgreadonly` user; running SQL as the database superuser through the pod is not allowed. The Key Vault secrets
    (`cp-steccm01-listing-datasource-password`, `LISTING-SYSTEM-USER-ID`): the owner's account gets 403 on
    `KV-STE-CCM-01`, so the platform team must confirm or run the patch's migration.
  - **Still to decide before deploying:** how the image is built (CI publishes it only on a push to `main`, `master`
    or a `team/*` branch, which also triggers ADO pipeline 460), and who raises the `cpp-aks-deploy` change (the
    patch is against `bc9102d1` and needs a rebase).

**STE values** (`ste/listing-service_values.yaml.j2`), the same data as WildFly on STE:

  - Datasources: in-cluster `postgres-postgresql:5432`, `listingviewstore` and `listingeventstore`, user `listing`,
    no TLS; db job against the existing role and databases (`CREATE DATABASE` only where missing).
  - Broker: `tcp://artemis-artemis-activemq:61616?enable1xPrefixes=true`, no TLS or credentials, as WildFly there.
    Audit off.
  - `LISTING_BASE_URL` `http://<stack>-internal.ingress01.ste.nl.cjscp.org.uk` (as courtscheduler);
    `LISTING_CLIENTS_HOST` the same host, port 8080 (D31): a mesh-internal ServiceEntry on 8080 with
    `routing-mesh-internal` routing every context's prefixes, which is where WildFly's `localhost:8080` Sidecar
    (`egress-localhost-bind`, WildFly pods only) forwards.
  - WebDAV: the namespace's `ftps-simulator`, user `librahttp`. Key Vault through the namespace's `springboot`
    workload identity. One pod, 1.5 to 2 GiB, `-Xmx1G`, as WildFly on STE 46.

**Before STE 46 can switch** (none done):

  1. Commit and push `team/boot` so `ci-build-publish.yml` builds the image; `hmcts/cpp-context-listing-service` does
     not exist in the ACR yet.
  2. Raise the patch in `cpp-aks-deploy`; run the Vault → Key Vault migration for `listing` on STE (the Key Vault's
     contents could not be listed from here).
  3. Deploy STE 46 with the Spring Boot tag; check the pipeline log line for `listing` flags and that
     `routing-mesh-internal` sends `/listing-*` to `listing-service-springboot-app`.
  4. Not yet checked: the WildFly datasource user on STE comes from a Secret (`DB_USERNAME`) that was not read;
     `listing` is assumed from the db job's context user.

**Production** needs Spring Boot values for each environment before the guard is lifted: Azure Postgres on 5432 with
SSL (no pooler anywhere in the deploy config, so the relay's session lock is safe), the HA broker with SSL, audit as
today, and `Recreate` is not needed (above). Liquibase: Spring Boot runs the viewstore changesets at start-up
(`LISTING_LIQUIBASE_ENABLED`, Liquibase's lock table serialises the pods); the event store's schema does not change.

| WildFly setting (today) | Spring Boot | Value |
|---|---|---|
| `wildflyDataSourcesServerName`, 5432, `listingviewstore` | `LISTING_DATASOURCE_URL`, `_USERNAME`, `_PASSWORD` | `jdbc:postgresql://<server>:5432/listingviewstore?ssl=true`; password from Key Vault |
| same, `listingeventstore` | `LISTING_EVENTSTORE_DATASOURCE_URL`, `_USERNAME`, `_PASSWORD` | as above |
| `wildflyMessagingArtemisNodes` (AMSBK01/02), SSL, HA | `LISTING_JMS_BROKER_URL` | `(tcp://<AMSBK01>:61616,tcp://<AMSBK02>:61616)?ha=true&sslEnabled=true&verifyHost=true&enable1xPrefixes=true`; STE: in-cluster broker, no SSL. Listing is the first Spring Boot service on CPP's `jms.topic.*` addresses |
| the framework's command queues | `LISTING_JMS_QUEUES` | `listing.handler.command,listing.controller.command` |
| `wildflyMessagingArtemisAuditNodes` (AAUBK01/02) | `LISTING_ARTEMIS_HOST_PRIMARY`, `_SECONDARY`, `LISTING_ARTEMIS_HA`, `_PORT`, `_SSL_ENABLED` | as court-list-publishing |
| audit enabled per environment | `LISTING_HTTP_AUDIT_ENABLED`, `LISTING_AUDIT_ENABLED` | as today (off in STE) |
| access-control interceptor | `LISTING_AUTHZ_ENABLED` | `true` |
| `java:/app/listing/users/system-user-id` | `LISTING_SYSTEM_USER_ID` | Key Vault |
| `hostInternal` | `LISTING_BASE_URL` | the stack's internal ingress, as courtscheduler |
| `localhost:8080` (Istio Sidecar `egress-localhost-bind`, WildFly pods only) | `LISTING_CLIENTS_HOST`, `LISTING_CLIENTS_PORT` | the stack's internal host, `8080` (D31) |
| `webdav.outbound.url`, `webdav.user`, `webdav.password` | `WEBDAV_OUTBOUND_URL`, `WEBDAV_USER`, `WEBDAV_PASSWORD` | as today; the code's defaults are local values (§10) |
| `messaging.jms.oversize.message.threshold.bytes=2097152` | `MESSAGING_JMS_OVERSIZE_MESSAGE_THRESHOLD_BYTES` | `2097152` (the code default is 262144) |
| — | `LISTING_WILDFLY_ROLLBACK_SUPPORT` | `true` until the owner ends the window |

WildFly-only settings with no counterpart: `handler.retry.*`, the framework's timer intervals,
`event.stream.self.healing`, and the WildFly metrics exporters.

## 9. Differences from WildFly

**Principle:** the migration is a drop-in replacement. Any client-visible divergence from the legacy
contract (paths, media types, `Accept` handling, status, response and error bodies, auth behaviour,
public events, MI events) is a defect to fix on the Spring side, not something clients adapt to.
None of the differences below is visible to the integration tests.

### Open differences

| Ref | Difference | Who sees it | Plan |
|---|---|---|---|
| P1 | Access control and audit are present but **off by default**: `cp-auth-rules-filter` with listing's DRL rules (`LISTING_AUTHZ_ENABLED=true` to enforce), `cp-audit-filter` (`LISTING_HTTP_AUDIT_ENABLED`, `LISTING_AUDIT_ENABLED`). A refusal is the filter's 403 (WildFly: 403 from the interceptor, body not compared). "System user" means membership of `System Users` (D7). | Every caller | Enable per environment at cutover; compare 403 bodies |
| P2 | Missing or unconvertible parameters get the framework's own 400 body, as on WildFly. Residual: a decimal for an integer parameter (`pageSize=1.5`) is a 400; WildFly answered 200 (it parsed it as `BigDecimal`). The generated interface's parameter is the contract's `Integer`. | Clients sending decimals for integer parameters | Accepted |
| P3 | Same status, different body (compared 2026-12-01, below): Spring Boot's error JSON (`error`, `path`, `status`, `timestamp`) where WildFly answered with the framework's `{"error": …}`, an HTML page or nothing. | Clients that read error bodies | Accepted |
| P14 | No `CJSCPPUID` header: 401 (cp-auth-rules-filter, hard-coded); WildFly answered 403 (access control with no user). | Callers that omit the header; the gateway always sends it | Accepted |
| P5 | `@Context HttpHeaders` is not injected into the hand-written query resources. Only the CSV resource reads it, inside a TRACE-level log supplier: an NPE only if TRACE is enabled for that class. | Nobody at INFO | Pass headers when the resource is next touched, or keep TRACE off |
| P7 | Commands run in process: a command-handler failure answers **500**; on WildFly the API answered 202 and the failure went to the DLQ (D11). | API clients | Tell API clients before cutover |
| P8 | ~~Inbound public events lose the framework's event-buffer ordering.~~ Not a difference: only the event processor subscribes to public events (the listener subscribes to listing's own events only), and WildFly gave the buffer to `EVENT_LISTENER`/`EVENT_INDEXER` components only (`SubscriptionManagerSelector.selectFor`, framework 17.104.1). The processor got `BackwardsCompatibleSubscriptionManager`: interceptor chain, no buffer, 15 concurrent sessions, as on Spring Boot. | None | Closed (Q10) |
| P9 | New response header `X-Correlation-Id` on every response (logging standard). Additive. | None expected | — |
| P10 | Events on `listing.event` carry no position, are published by the command thread with no `event_log` row, and nothing is written to the event store. | MI, and any listener that fills gaps from `event_log` | **Closed by the relay** (§6) while `LISTING_WILDFLY_ROLLBACK_SUPPORT=true`. Returns when the setting is turned off, which requires MI to have moved off listing's event store first |
| P11 | Aggregates rebuilt from the viewstore can, in edge cases, emit different events than WildFly did (§5). | Event consumers | Gate: integration tests unchanged |
| P12 | The Artemis URL needs `enable1xPrefixes=true` (CPP's addresses are `jms.topic.*` / `jms.queue.*`). | Ops | Helm values at cutover |
| P13 | No JMX system commands (D29). Nothing runs one against listing automatically; the Jenkins jobs that can (`jmx_job`, `tjmx_job_new`, `jmx_rebuild_and_catchup`) are manual and generic (local clones checked 2026-12-01, not live run history). What to do instead: "System commands" below. | Ops tooling | Ops to confirm `SUSPEND` is not used on listing and to block `CONTEXT=listing` in the JMX jobs |
| P15 | The court-list publish status query returns only the requested court centre's latest status per list type (D34). WildFly's query could also return rows of other centres, types or dates that shared a timestamp. | Callers of the `courtListPublishStatus` query: they now get only the rows they asked for | — (a fix) |

### System commands

WildFly's framework (17.104) accepted these over JMX, through `runSystemCommand.sh` or the Jenkins JMX jobs. Spring
Boot listing accepts none (D29). What to do instead:

| Command | What it did on WildFly | On Spring Boot |
|---|---|---|
| `CATCHUP`, `VERIFY_CATCHUP` (with `RECREATE_VIEWSTORE`) | Rebuilt the viewstore by replaying `event_log` through the listener | **Never.** The viewstore is the source of truth; `event_log` holds only what the relay copied, and nothing new once rollback support is off. A switch from WildFly is caught up at start-up (§6) |
| `listing-selective-catchup` script (removed) | Rebuilt chosen hearings' viewstore rows from `event_log` | **Never**, for the same reason. Fix data with a command, or a reviewed SQL change on the viewstore |
| `SUSPEND`, `UNSUSPEND` | Held commands in `stored_command` and re-sent them on resume | Scale the deployment to zero and back; callers get errors meanwhile instead of queued commands |
| `REFRESH_FEATURE_CACHE` | Reloaded feature toggles at once (they reload every 10 minutes anyway) | Not needed: no listing handler is feature-controlled (`NoFeatureControlTest`) |
| `REPLAY_EVENT_TO_EVENT_LISTENER` | Re-ran one `event_log` event through the listener | Not needed: the listener runs in the command's transaction. A failed public event is re-driven from the broker's dead-letter queue |
| `INDEXER_CATCHUP`, `REPLAY_EVENT_TO_EVENT_INDEXER` | Event-indexer catch-up and replay | Not applicable: listing has no indexer |
| `REBUILD_SNAPSHOTS` | Regenerated aggregate snapshots | Not applicable: aggregates are rebuilt from `viewstore_supplement` (§5) |
| `PING` | Wrote a log line | `/listing-service/actuator/health` |

The full-environment shutter scales deployments to zero; it does not use JMX and covers Spring Boot listing as
long as its deployment is in the stack's namespace.

### Resolved, kept faithful to the legacy contract

- **Context root `/listing-service`**, as the WAR. Actuator is under the same root (new surface, not a changed one).
- **Query responses carry no `_metadata`.** All generated query resources used `OkStatusEnvelopePayloadEntityResponseStrategy`: 200 with the envelope payload, header `CPPID` = the envelope id; `null` payload → 404; no envelope → 500. Commands use `AcceptedStatusNoEntityResponseStrategy` (202, no body). Reproduced and tested (`QueryApiControllerTest`).
- **The 5 hand-written query resources** are called unchanged, with the arguments JAX-RS gave them (query params, `CJSCPPUID` as `UUID`, the body as JSON-P; a missing primitive `restricted` = `false`; a `null` response = 204). (Was P4.)
- **`duplicate-unallocated-hearing` body is optional**, as in the RAML (`!!null`); an empty body for the other media types is still 400 (its body: P3). (Was P6.)
- **A media type the operation does not have** gives WildFly's empty 406 (`Accept`) or 415 (`Content-Type`), before access control as on WildFly (`ActionHeaderFilter`). Until 2026-12-01 access control answered first, with 403, or 400 for plain `application/json`.

### Still to verify against a running WildFly

1. ~~The exact error bodies~~: captured 2026-12-01 (below).
2. Whether `metadataFrom()` carries `streamId` / `stream.version` onto public events. If it does, they are part of the public-event contract.

### Error responses compared

`tools/it/compare-error-bodies.sh` sends 21 failing requests to the WildFly WAR (`17.104.35-ras-SNAPSHOT`)
and to the Spring Boot jar on the same stack, with access control on, and diffs status, `Content-Type` and
body. 2026-12-01: **19 of 21 statuses match**. The two that differ are P2 and P14.

| Request | WildFly | Spring Boot |
|---|---|---|
| Command body breaks its schema; required or unconvertible query parameter; hearing id not a UUID | 400, framework body | Same status and body (`Content-Type` differs on the command) |
| Query for a hearing that does not exist | 404, empty | Same |
| `Accept` the query does not produce (including plain `application/json`); `Content-Type` the command does not consume | 406 / 415, empty | Same (fixed 2026-12-01; was 403 or 400) |
| User in no group | 403, `Access Control failed for json envelope … Rules failed to match` | 403, Spring error JSON (P3) |
| Command with an empty body, or a body that is not JSON | 400, `JSONException` text or the framework's `Invalid JSON provided …` | 400, Spring error JSON (P3) |
| Date parameter not a date | 500, HTML page | 500, Spring error JSON (P3) |
| Unknown path; wrong method; `Accept: */*` | 404 / 405 / 400, empty | Same status, Spring error JSON (P3) |
| Decimal for an integer parameter | 200 | 400 (P2) |
| No `CJSCPPUID` header | 403 | 401 (P14) |

### Audited and confirmed not breaking

- **Event JSON from the domain model:** `tools/fidelity/run-event-json-fidelity.sh` serialises 86 example payloads on the legacy stack (Java 17, Jackson 2.12.7, GlassFish `javax.json`, built from `origin/team/ras`) and on the Spring Boot stack (Java 25, Jackson 2.21.7, Parsson). Byte-identical for all 74 valid payloads, on the mapper output and on the `JsonObject.toString()` form that reaches the event store and JMS; the 12 invalid examples are rejected identically. This proves the model and mapper layer, not yet whole envelopes.
- **Repository `save` semantics:** DeltaSpike's rule (persist when not found) is kept by `DeltaSpikeJpaRepository` (§14).
- **Two native queries cast text to `uuid`:** same values as Hibernate 5's pg-uuid conversion (§14).
- **`ZonedDateTime` zone after deserialisation:** kept as legacy (`UTC`, not `Z`) by disabling `NORMALIZE_DESERIALIZED_ZONE_ID` (§14).

## 10. Before go-live

| Item                                                                                                                                                                                                                   | Status               |
| ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------- |
| Event-store relay as the publisher of `listing.event`, stream positions (§6) | **BUILT** |
| Round-trip rollback rehearsal on the integration-test stack: Spring Boot → WildFly WAR → Spring Boot → WildFly WAR on the same data (§6; `tools/it/rollback-rehearsal.sh`). Passed 2026-12-01 with the base branch's WAR (`17.104.35-ras-SNAPSHOT`) | **BUILT** |
| Re-entry catch-up at Spring Boot start-up, so that returning from WildFly is also a plain deploy (§6) | **BUILT** |
| Agree and announce the rollback-window rule: every change to events, viewstore schema or subscriptions also goes into the WAR until the owner ends the window by setting `LISTING_WILDFLY_ROLLBACK_SUPPORT=false` (§6). Draft notice below | **OPEN**     |
| Before `LISTING_WILDFLY_ROLLBACK_SUPPORT=false`: move MI off listing's event store (query endpoint) and remove its `listingeventstore` datasource from `cpp-aks-deploy` (§6)                                           | **OPEN**     |
| Never run WildFly and Spring Boot at once when switching (§6, §8). Moving to Spring Boot: in place, no `Recreate` (D30). Going back: scale Spring Boot to zero first, or check the delete comes first in the dry-run plan | **DONE** (design) |
| Align `stream_status` with `event_log` for every stream at cutover (§6): done by the re-entry catch-up, which applies every event after the watermark where it is its stream's next position | **BUILT** |
| Confirm the event-store connection is not behind a transaction-pooling proxy (§6). Direct on 5432 in every environment; no pooler in the deploy config (§8) | **DONE** |
| Check the private-event processors tolerate a duplicate published after a relay crash (§6). They did not, on either runtime; they now skip a copy by event id (D28) | **DONE** |
| One-off backfill of `viewstore_supplement` from the existing event store (§5): the first start's catch-up, from watermark 0. A hearing deleted before cutover gets its tombstone properties from the latest event in its stream that carried the whole hearing (an approximation) | **BUILT** |
| Confirm production's event-linking compatibility setting is off (§6). `"false"` in the base values for every environment (§6) | **DONE** |
| Confirm production's `listingeventstore` has no trigger calling `update_publish_queue()` or `update_pre_publish_queue()` (§6). Same schema as STE 07, which has none (owner, 2026-12-01)                                                                                          | **DONE**     |
| `cpp-aks-deploy`: listing on the `springboot-app` chart by courtscheduler's tag route (D30). Patch drafted for STE (`build/aks-deploy/listing-springboot-ste.patch`, §8); to raise | **OPEN** (`cpp-aks-deploy`) |
| STE 46 switch: image built from `team/boot` (needs commit and push), Vault → Key Vault migration for `listing` on STE, then deploy with the Spring Boot tag (§8) | **OPEN** |
| Production configuration: Spring Boot values for every other environment (Azure Postgres with SSL, HA broker with SSL, audit), then lift the STE-only guard (§8) | **OPEN** (`cpp-aks-deploy`) |
| Q10: ordering of inbound events per stream without the framework's event buffer. No change: WildFly never buffered the processor, the only consumer of public events (P8) | **DONE** |
| Capture WildFly's error bodies and compare (P2, P3): `tools/it/compare-error-bodies.sh`, 19 of 21 statuses match; 406/415 fixed; the rest accepted (§9) | **DONE** |
| JMX system commands (P13): removed and documented (D29, §9 "System commands"). Left for ops: confirm `SUSPEND` is not used on listing, and block or document `CONTEXT=listing` in `jmx_job`/`tjmx_job_new`/`jmx_rebuild_and_catchup` | **OPEN** (ops) |
| Tell API clients that a failing command now answers 500 (P7). Draft notice below, with P3 and P14 | **OPEN**     |
| `webdav.password=listing` default in `XhibitSessionConnectionParameters`: kept as it is (owner, 2026-12-01); deployments set `WEBDAV_PASSWORD` (§8) | **DONE** |
| Confirm where the `/listing-query-api/...` gateway prefix is rewritten. Istio VirtualService from the `gateway` block of the listing values (haproxy locally); the Spring Boot values need the same block (§8) | **DONE** |
| Accept, or ask for a port of, `AggregateSerializationTest` (§13). Ported: the checker is in `cp-framework-compat`'s test fixtures under its original package, and the test runs unchanged | **DONE** |
| Keep or retire `listing-performance-test`. Skipped: not migrated, not run (owner, 2026-12-01); since removed from the WildFly branch too | **DONE** |
| An enabled-audit test against the embedded broker; `requestId` in the logging MDC (the standard lists it, the template does not set it). `AuditEnabledTest`; it found that audit on stopped the application starting (§14). `requestId` set by `TracingFilter` | **DONE** |
| Event-store relay library (D21): where it and `cp-framework-compat` (D26, extracted) are published and who owns them once a second context adopts them; confirm progression and hearing are next | **OPEN** |
| PMD                                                                                                                                                                                                                    | Deferred by decision |

### Notices to send before cutover (drafts)

**To teams that call listing's REST API** (§9 P7, P3, P14):

> Listing is moving from WildFly to Spring Boot on <date>. The API paths, media types and response bodies of
> successful calls do not change. Three things change when a call fails:
>
> 1. A command that fails while it is processed now answers **500** at once. Until now it answered 202 and
>    the failure went to a dead-letter queue. A 202 now means the command was processed.
> 2. A request without the `CJSCPPUID` header answers **401**, not 403.
> 3. Error response bodies for 400, 403, 404, 405 and 500 follow Spring's error format
>    (`error`, `path`, `status`, `timestamp`); status codes are unchanged except as above. Do not parse error
>    bodies.
>
> A decimal sent for an integer query parameter (for example `pageSize=1.5`) is now refused with 400.

**To developers working on listing** (§6, the rollback window):

> Until listing's owner sets `LISTING_WILDFLY_ROLLBACK_SUPPORT=false`, listing can be rolled back to the
> WildFly WAR by redeploying it. That only stays true if every change to listing's event types or payloads,
> viewstore schema, or event subscriptions (names and selectors) is also made in the WAR's branch and released
> with it. Changes that touch none of these need not be. If in doubt, ask before merging.

## 11. Testing

  - **Integration tests:** `listing-integration-test`, unchanged from the base branch, run with Maven exactly as for WildFly, against the Spring Boot jar on the CPP developer stack with rollback support on (`tools/it/run-integration-tests.sh`): **338 run, 0 failing, 3 disabled upstream, reruns off** (2026-12-01, after D29, D31 and the sync with the WildFly branch, which added `OffenceOrderOnExistingHearingIT`; server log clean). Earlier the same day: 335 run, 0 failing, after D28 and the 406/415 fix, when the processor recorded 2,062 events and skipped none. The stack scripts now start the jar `bootJar` just built: they named `cpp-context-listing-0.0.999.jar`, and after the default version became `25.0.999` two runs that day tested a stale jar (the new IT failed on it, which exposed this). The relay kept `listingeventstore` complete throughout (no unnumbered or queued events, outbox empty at the end). WildFly there runs only wiremock and a no-op stand-in for the JMX MBean the tests call.
  - **No test changes:** `listing-integration-test` is identical to the WildFly branch (`feature/boot-migration-baseline-team-ras-2026-11-19`, §13); `ListingEventStoreUtility` checks `event_log` again, which the relay keeps (D17 reverted).
  - **Event-store relay:** `EventStoreRelayTest` (15 tests on real Postgres: numbering after existing events, contiguous positions, crash retry, divergence, catch-up of WildFly leftovers before own leftovers, watermark clamp after an emptied `event_log`, queueing-trigger guard, one-way switch-off, relaying on the relay thread only (never the committing thread), waiting for lock 42 while another relay holds it, and several pods: 4 relays and 8 writers on one database, 200 events numbered contiguously and published in order, none twice) and `EventStoreRelayIntegrationTest` (the listing service with rollback support on: events stored, numbered, published with positions; catch-up applies a WildFly-written event once).
  - **Unit tests:** 2,640 across the modules, 0 failing, 2 skipped (2026-12-01, every test task re-run without Gradle's cache, after D31 and the sync with the WildFly branch, §13). `HearingDaysEnrichmentServiceTest.shouldEnrichSingleHearingForCrownJurisdiction` fails now and then upstream: its random dates sometimes include a day it has not stubbed reference data for. Among them the two above, `NoEventStoreTest` (a command on a real Postgres container: viewstore written in the command transaction, event published with its stream id, next command sees the rebuilt aggregate) and `AccessControlTest`.
  - **Rollback rehearsal:** `tools/it/rollback-rehearsal.sh` after the integration run (§6). Passed 2026-12-01.
  - **Error responses:** `tools/it/compare-error-bodies.sh`, WildFly WAR vs Spring Boot jar on the same stack (§9).
  - **Added 2026-12-01:** `ProcessedEventsTest` (a copy skipped; a failed attempt retried; two deliveries at once handled once; purge) and `PrivateEventListenerTest` (D28); `AuditEnabledTest` (audit on against the embedded broker: the command is audited on `jms.topic.auditing.event`, listing's messaging keeps its own connection factory); `AccessControlTest` (406/415 before access control); `TracingFilterTest` (`requestId`); `AggregateSerializationTest` runs again, and the checker's own 5 tests; `NoFeatureControlTest` (no handler is feature-controlled, P13); `ClientsBaseUriFactoryTest` (the clients' host replaces `localhost`, D31).

## 12. Why: the main decisions

### 12.1 Build: Gradle, Java 25, latest GA Spring Boot (D1)

Listing built with Maven against the Justice parent `service-parent-pom` 17.104.4 (`javax.*`,
effectively end of life) into a WildFly WAR. Courtscheduler, already migrated, uses Gradle, Java 25
and Spring Boot 4.1, and so does the HMCTS template; adopting the same lets its build files and
conventions be copied almost verbatim.

| Component | Version | Rule |
|---|---|---|
| Build tool | Gradle 9.9.1, via the wrapper | latest GA at the start of the migration |
| Java | 25 (LTS) | Gradle toolchain |
| Spring Boot | 4.1.2 | latest GA, set once in `gradle.properties`; move to 4.2.x when it is GA, in a commit of its own |
| Runtime image | `hmcts/apm-services:25-jre` (fallback `eclipse-temurin:25-jre`) | as courtscheduler |

"Latest" is a policy: upgrade when a newer GA ships (Renovate is configured), never on a milestone or
release candidate, never mixed with feature work. Migration is in place: legacy modules joined
`settings.gradle` one at a time, so the diff reads as edits rather than file moves.

- **Consequence:** the Maven build no longer compiles on `team/boot` (modules moved to Jakarta). The
  legacy side of every comparison is built from a temporary worktree of `origin/team/ras`. The poms
  stay untouched until they are deleted in one reviewed change.
- **Rejected:** keeping Maven (diverges from courtscheduler and the template); Spring Boot 4.2.0-RC2
  (not GA); Java 21 (courtscheduler is already on 25).

### 12.2 Event POJOs generated once, kept in the repository (D2)

About 300 classes in `listing-domain-event` were generated on every Maven build by the Justice
`pojo-generation-plugin` 17.104.0 from the event JSON schemas; listing imports them 838 times, and
their JSON shape is the contract for the MI and public events. The generator is only in the CPP
Artifactory (VPN).

- **Decision:** run the same generator once, with the same settings, and keep its output in
  `listing-domain-event/src/generated/java`. `@Event` and the rest of `framework-api-domain` are
  copied with the same package, so the generated files are byte-identical to the Maven output.
- **Regenerate** after a schema change: `tools/pojo/regenerate-generated-sources.sh` (runs the
  generator in a worktree of the legacy base branch with this branch's schemas, for every module that
  generates). A reviewer checks the files as "identical to the Maven output" by re-running it and
  seeing an empty diff. It needs JDK 17, Maven and the CPP Artifactory, but no Python: the merge step,
  `tools/pojo/MergeGeneratedPojos.java`, is a single-file Java program the JDK runs without compiling. It also
  renames the Jakarta EE packages in the kept adapter classes (`javax.inject` → `jakarta.inject`,
  `javax.ws.rs` → `jakarta.ws.rs`), and stops if one ever uses CDI or EJB.
- **One module (D32).** Maven generates the shared classes (`uk.gov.justice.core.courts.*` and others) in
  every module whose schemas `$ref` them: `listing-command-api`, `listing-command-handler`,
  `listing-event-processor` and `listing-domain-event` each had a copy. The Spring Boot jar loads one copy
  per class name, in that order. The regeneration script now runs `tools/pojo/MergeGeneratedPojos.java`,
  which keeps one copy of each class in `listing-domain-event/src/generated/java` (534 classes) and
  leaves the other modules only their framework adapter classes (`uk/gov/justice/api/**`). The rule:
  - The first module in that order wins, so the kept copy is the one the jar already loaded. Checked:
    every listing class in the jar is byte-identical before and after.
  - Copies that differ only in `serialVersionUID` count as one class (267 of the 287 shared).
  - 20 classes have different shapes in different modules. Seven only nest a type from another package
    with the same values, so their JSON is the same. The rest have extra or different fields, for
    example `NonDefaultDays` (the API's request shape vs the handler's) and
    `AllocatedHearingUpdatedForListingV2` (`isGroupProceedings` only in the processor's copy).
    `CONFLICTS` in `tools/pojo/MergeGeneratedPojos.java` lists each one and the copy kept. A new difference stops the tool
    until someone decides it and adds it there, so a schema change can no longer silently change which
    shape runs.
  - Before the merge, no hand-written code called a member that exists only in a dropped copy (a
    bytecode check of the jar). Now the compiler checks that.
  - Each file is still byte-identical to Maven's output for one of the modules. The WAR (Maven) still
    generates per module; which copy WildFly loads was not checked.
  - The generator also puts a type defined inside a shared schema into the package of whichever schema
    pulled it in, so one class can come out in several packages. For example, `custodyEstablishment`
    (defined in `personDefendant.json`) came out in 9 packages. 26 such copies are used by nothing, and
    the tool drops them (`UNUSED_DUPLICATES` in `tools/pojo/MergeGeneratedPojos.java`, 560 → 534 classes). It stops if a
    listed class has no identical copy that is kept, is used by a kept POJO, or has `@Event`; the
    compile catches hand-written use. Runtime-only use was checked too: event classes are found by
    `@Event`, handler payloads are loaded from the `Envelope<X>` in a handler's signature, and no
    config or resource names a POJO class. Checked: every other class file is byte-identical; unit
    2,640/0 failed and docker IT 338/0 failed against the jar without them. 32 other
    identical copies are still in use; the 29 hand-written converters between such copies (e.g.
    `core.courts.Marker` → `listing.events.Marker`) would have to change, so they are left as they are.
- **Proof:** `tools/fidelity/run-event-json-fidelity.sh` (§9).
- **Risk:** a schema change without regeneration leaves the classes stale; add a CI check that runs
  the script and fails on a diff.
- **Rejected:** generating on every Gradle build (needs the Artifactory on every build); publishing a
  versioned jar (a release per schema change; fits the public events later); OpenAPI Generator models
  (different class shape, 838 call sites to rewrite, event bytes at risk).

### 12.3 The event-store relay: a reusable library, not a port of the framework (D19–D21)

**How the framework does it** (17.104.1 jars, read from the bytecode):

| Step | Class | What it does |
|---|---|---|
| Append | `EventInsertionStrategy`, `EventJdbcRepository` | Inserts into `event_log` with `event_number NULL`, `previous_event_number NULL`, `is_published FALSE`. The position is the aggregate version, read back from `event_log` |
| Stream row | `EventStreamJdbcRepository` | `INSERT INTO event_stream (stream_id, date_created, active) … ON CONFLICT DO NOTHING` |
| Numbering | `EventNumberLinker` (EJB timer) | `pg_try_advisory_xact_lock(42)` (`ADVISORY_LOCK_KEY = 42L`), `MAX(event_number)`, numbers unnumbered rows `ORDER BY date_created`, queues them in `publish_queue` |
| Publishing | `EventPublishingTimerBean` (EJB singleton), `LinkedEventPublisher` | Takes one row at a time (`… ORDER BY date_queued LIMIT 1 FOR UPDATE SKIP LOCKED`); `LinkedJsonEnvelopeCreator` adds `eventNumber` and `previousEventNumber`, then publishes |

Every generated MDB has `maxSession` = `${property.mdb.<component>.maxSession:15}`, so consumers
process 15 messages at once; listeners restore order per stream by position and fill gaps from
`event_log`; processors are unordered.

**Options:**

| Option | Assessment |
|---|---|
| A. Port the framework's write path (73 classes in `event-source`, `event-repository-jdbc`, `event-publisher-timer`, `published-event-processor`, `event-publisher-jms`), later the read path (108 more) | Every EJB timer, `UserTransaction`, CDI bean and JNDI lookup must be replaced, so it is no longer the framework's code and gets none of its fixes. Brings back the event store in the command path, positions read from `event_log`, timers, two queues and a publishing delay |
| **B. Purpose-built relay as a context-neutral library** | **Chosen.** What is shared between contexts is the data contract (same Liquibase, same tables, same message format), and that is what the library writes |
| C. Run the framework jars inside Spring Boot | Not feasible: EJB timer service, `UserTransaction`, JNDI, and `javax` on a `jakarta` runtime |
| D. A listing-only relay, made reusable later | Making it neutral now costs little; extracting it later means re-reviewing moved code |

**What the library contains** (a Gradle module in this repository first; it may depend on Spring
JDBC and transactions only and must not import listing classes; it moves to its own repository when
a second context adopts it):

| Part | Responsibility |
|---|---|
| `event_outbox` changeset | Included in each context's viewstore changelog |
| `OutboxWriter` | Called once per command from the context's `EventSource.append`, in the command transaction: one batch insert of the command's events, then one relay wake-up after the commit. Its `afterCommit` helper also serves listing's direct publishing when rollback support is off |
| `StreamStatus` | Next `position_in_stream`: locks the framework's `stream_status` row and moves it on by one, as WildFly's listener would |
| `EventStoreRelay` | The steps in §6 |
| `EventPublisher` (SPI) | Receives each event with event numbers added; listing implements it with `JmsEnvelopeSender` |
| Triggering | After commit; poller for crash leftovers; drain on graceful shutdown |
| Start-up guard | Refuses to start if a trigger on `event_log` calls `update_publish_queue()` or `update_pre_publish_queue()` |
| Re-entry catch-up, watermark | §6 |
| Configuration | `enabled` (listing: `LISTING_WILDFLY_ROLLBACK_SUPPORT`), event-store datasource, batch size, poll interval, lock key (42) |
| Tests | Testcontainers Postgres with a vendored copy of the framework's event-store changesets |

**The question for each later context:** can its aggregates be rebuilt without reading `event_log`?
Yes (listing): use the library as it is. No (possibly progression or hearing): it must write
`event_log` in the command transaction and read it back, which is the framework's design; porting
the framework's read path (about 40 classes: `EventJdbcRepository` reads and snapshots) is then
justified, and the library's numbering-and-publishing half still applies.

**Follow-on, done:** the framework compatibility layer, the bigger reuse candidate, is extracted into
`framework/cp-framework-compat` under the framework's original packages (D26).

## 13. Working on the code

- **Layout.** Every business module is in the Gradle build, migrated in place. Two modules are not listing's
  and are meant for every CQRS context that migrates next (progression, hearing, …); neither may import a
  context's code:
  - `framework/cp-framework-compat` (D26): the Justice framework code the handlers, aggregates, listeners and
    processors use, ported from release-17.104.0 (Jakarta, Jackson 2.21, no CDI) with the framework's own unit
    tests and test-utils, under the **original** package names (`uk.gov.justice.services.*`,
    `uk.gov.justice.domain.*`), so a context's code compiles against it unchanged. Produced by the one-off
    migration scripts `port_framework_primitives.py` then `extract_framework_compat.py`.
    `listing-domain-common` re-exports it.
  - `framework/event-store-relay` (D19–D24, D33): the outbox, `stream_status` positions, the relay, the
    re-entry catch-up and the rollback-support switch, with test fixtures holding the framework's event-store
    and `stream_status` schemas. A context plugs in an `EventPublisher` and a `CatchUpHandler` and includes the
    relay's Liquibase changelog (listing: `EventStoreRelayConfiguration`). Generated sources (event POJOs, XHIBIT JAXB classes,
  remote REST clients) live in `src/generated/java` (D2); the event and command POJOs once, in
  `listing-domain-event` (D32). The migration's `deframe_module.py`, now `tools/migration/Deframe.java`, applied
  the mechanical rules (`javax`→`jakarta`, `@Stateless`→`@Component @Transactional`, DeltaSpike→Spring
  Data, framework `@Value`→Spring `@Value`). `listing-service` is the Spring Boot application.
- **No Python** (2026-12-03, owner): the repository has no Python scripts. The tools a developer runs are Java
  single-file programs (`tools/pojo/MergeGeneratedPojos.java`, `tools/contract/ContractTools.java`,
  `tools/it/ItTools.java`, `tools/migration/Deframe.java`) and shell scripts. `Deframe.java` is the Java port of
  `deframe_module.py` (checked identical on all 881 Java files of the WildFly branch); the other one-off migration
  scripts (`tools/migration/*.py`) were removed once their output was in the tree. Checked with Python blocked
  (any call fails): the POJO regeneration reproduces all 7 generated folders, the contract check passes with the
  same report, the rollback rehearsal passes, the error-body comparison regenerates the same output, and the
  event-JSON fidelity harness passes (160 files); the comments that name them in the files they produced (the
  `cp-framework-compat` headers, the module `build.gradle` headers) record how each file was made.
- **Not migrated:** `listing-event-sources` (Maven only), `listing-healthchecks` (actuator health
  replaces it: it only told the framework's health checks to skip the job and file stores, which Spring Boot listing does not have; the WAR keeps it), `listing-selective-catchup` and `runSystemCommand.sh` (removed, D29), `listing-performance-test` (removed
  upstream too). `listing-integration-test` runs with Maven, identical to the WildFly branch.
- **Keeping up with the WildFly branch:** the WildFly line for this migration is
  `feature/boot-migration-baseline-team-ras-2026-11-19`. Its changes since this branch's base are brought over file
  by file in the working tree: a file this branch has not touched is taken as it is; a file it has touched gets a
  three-way `git merge-file` (base, this branch, the WildFly branch); new files get the same `javax`→`jakarta`
  rules: `java tools/migration/Deframe.java <files or module dirs>` (prints what it rewrote and any framework API it
  leaves for a hand change). Last synced 2026-12-01 at `77522206f`: LPT-2677 offence ordering (`OffenceOrdering` in `listing-common`,
  the event listeners, the XHIBIT court-list mapper, the public court-list assembler, `CourtToEventConverter`),
  `OffenceOrderOnExistingHearingIT`, and the removal of `listing-performance-test`. One conflict, imports only.
- **Published view of this document** (D25): generated from this file, with its figures, by a renderer kept
  outside the repository, and republished after every change to this file.
- **CI** (D8): courtscheduler's GitHub Actions; `cyclonedxDirectBom` and publishing copied verbatim, with its CodeQL
  config, Dependabot config and pull-request template. No `azure-pipelines.yaml` on this branch. Not copied:
  `CODEOWNERS` (needs listing's owning team) and courtscheduler's `.gitleaksignore` (it suppresses one of
  courtscheduler's own commits).
- **Run locally:**

  ```sh
  docker compose up -d db artemis                      # PostgreSQL 16 (55435) + Artemis (61626)
  ./gradlew :listing-service:bootJar
  SERVER_PORT=18080 \
  LISTING_DATASOURCE_URL=jdbc:postgresql://localhost:55435/listingviewstore \
  LISTING_JMS_BROKER_URL=tcp://localhost:61626 LISTING_JMS_USER=listing LISTING_JMS_PASSWORD=listing \
    $JAVA25/bin/java -jar listing-service/build/libs/cpp-context-listing-0.0.999.jar
  ```

  Starts in about 22 s, applies the viewstore changelog, logs JSON only to stdout.
- **Keep the contract in step with the RAML** after every merge of `team/ras` or `main`:
  `./gradlew :listing-service:generateContract` then `./gradlew :listing-service:checkContract`
  (must print PASS; the report goes to `build/reports/contract-check.md`). Both run
  `tools/contract/ContractTools.java`, a single-file Java program; Gradle supplies SnakeYAML. No Python.
- **Evidence that behaviour is unchanged:** the contract check (32 paths, 55 media-type usages);
  the event-JSON fidelity harness (§9); the framework's own unit tests, ported (267); all unit tests
  (§11); every legacy test passing with the same counts, unchanged apart from imports.
- **Tests not run under Gradle:** `FindSchemaDuplicatesTest` (already `@Disabled` upstream).
  `AggregateSerializationTest` runs, unchanged: WildFly snapshots aggregates during the rollback window,
  so it still matters.
- **Reviewer checklist:**
  - No new file under `META-INF/` (no `beans.xml`, no `persistence.xml`).
  - No new dependency on a Justice Services or `cp-event-store` artefact.
  - Any new endpoint exists in the OpenAPI spec first, its controller implements the generated
    interface, and it has a Drools rule.
  - Any new `@ExceptionHandler` returns the shared error body shape.
  - Request bodies are validated by the everit schema filter, not Bean Validation alone.
  - Commands still return 202 on success; any client-visible change gets a row in §9.
  - Nothing writes `event_log` or `event_stream` except the relay; no `@Transactional` spans two
    datasources.
  - stdout is JSON only.
  - Any change to a decision or the design updates this file (D25).

## 14. Problems solved during the migration

Recorded so nobody undoes them.

- **Spring banner broke JSON-only stdout:** `spring.main.banner-mode: off`.
- **Audit on stopped the application starting:** cp-audit-filter-springboot adds a second `ObjectMapper`
  and registers its connection factory and JMS template as `@Primary`. Listing's beans then could not
  choose a mapper, and its commands and events would have gone through the audit factory, without
  `enable1xPrefixes`. `AuditFilterConfig` keeps the three beans for the library, which asks for them by
  name. Found by `AuditEnabledTest`; the integration tests run with audit off.
- **Action names are not always the media type:** 12 media types map to an action name that is not
  their token, and one response type is shared by 7 query actions. The action is resolved per path,
  method and media type from `x-cpp-action` in the spec (`ActionHeaderFilter`), not from the token. Don't
  "fix" the `.drl` files.
- **Counting:** the RAML at the branch point has 32 paths, 34 request and 14 response media types (55
  usages), not the "30 paths / 104 media types" of the October plans.
- **Missing `javac -parameters`** would have broken every event read (`ParameterNamesModule`); added
  to the root `build.gradle`, as the legacy parent pom did.
- **Jackson 2.12 → 2.21,** each change adapted and proved by the framework's own tests: the enum
  to-string resolver is built eagerly (else every enum read NPEs); `NORMALIZE_DESERIALIZED_ZONE_ID`
  disabled (zone stays `UTC`); removed APIs replaced by what they delegated to. Parsson returns `null`
  from `getConfigInUse()` where GlassFish returned an empty map; listing never calls it.
- **Naming strategy:** Spring Boot's snake_case default would have broken native-query aliases
  (`… as totalCount`); `PersistenceConfiguration` sets Hibernate's own strategies.
- **`save` semantics:** Spring Data `merge`s an entity with an id; DeltaSpike persisted it when a
  count found no row. `merge` also selects four query-only `Hearing` columns that are not in the table,
  so every new-hearing save would have failed. `DeltaSpikeJpaRepository` implements DeltaSpike's rule.
  (A Spring Data fragment was tried first: fragments are only found on a repository's direct
  interfaces.)
- **Hibernate 7 removed two tolerances:** text into UUID columns (two queries now `cast(… as uuid)`;
  same values); jsonb via Hibernate 7's own JSON mapping with a Jackson 2 mapper configured as
  hibernate-types' default.
- **A rewrite rule bug:** DeltaSpike's `@QueryParam` → `@Param` must apply only to files that imported
  DeltaSpike's `QueryParam`, not JAX-RS interfaces.
- **The document generator client is `javax`-only:** listing's `DocumentGeneratorClient` reproduces
  its request (taken from the jar's bytecode), pinned by a `MockRestServiceServer` test (D6).
- **Jersey vs RESTEasy:** Jersey's response-headers map doesn't `equals` a plain
  `MultivaluedHashMap`; RESTEasy (what WildFly ran) does, so `resteasy-core` supplies the
  `RuntimeDelegate` (D5).
- **One JUnit 4 class really ran on Maven** (`CourtServicesMapperTest`, 14 tests): left unchanged;
  Gradle adds the vintage engine.
- **CDI discovered every class** (`bean-discovery-mode="all"`); the Spring wiring reproduces that with
  a component scan rather than annotating classes.
- **Wrong turn:** the first fidelity harness read the root pom's parent version, so all legacy
  conversions failed with `ClassNotFoundException`; the legacy side is now built from a `team/ras`
  worktree.

## 15. Phase 0 findings

Static code reading on 2026-11-20. The detailed matrices were not kept (D25); re-run the analysis if
the detail is needed.

- **Commands → events (A1.1):** 95 distinct command action names (75 with a handler `@Handles`;
  32 REST actions). 129 private event types defined, 110 emitted by current code (the rest legacy or
  dead). 34 public events declared and sent; 32 reachable from a command
  (`public.events.listing.hearing-unallocated` and `public.listing.hearing-requested-for-listing` are
  not).
- **Commands → MI events (A1.2):** all 16 MI event names verified against mi-reportdata; 14 are
  emitted today (the non-v2 `hearing-allocated-for-listing` and `allocated-hearing-updated-for-listing`
  only exist in historical streams).
- **Inbound (A1.3):** 28 public events subscribed and handled; the processor subscribes to 60 private
  events and handles 58; the listener has 84 subscription entries (82 unique) and 79 `@Handles`.
  Two event sources: `listing` → `listing.event`, `public.event.source` → `public.event`.
- **Configuration (A1.5):** 9 `@Value` usages (7 keys) in listing's code; datasources `DS.listing`,
  `DS.eventstore` (and the framework's `DS.system`); 3 JMS destinations (`listing.handler.command`,
  `listing.event`, `public.event`); 65 framework configuration keys in the bundled jars; no Helm values
  in this repository (they live in `cpp-aks-deploy`).
- **`SeedHearingAggregate` (A1.6):** 318 lines, driven by 5 commands (all called from progression),
  emits 7 event types; its state (`seeded` and `existing` hearings per sitting day) is in no viewstore
  table, hence `viewstore_supplement`. Ported unchanged.
