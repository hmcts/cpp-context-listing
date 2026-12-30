# Show "Bulk defendant" for bulk civil cases on hearing lists (CAD-979)

## Problem

On the Publish and download hearing lists, a bulk civil case (the lead case of a
civil case group, listed in a group-proceedings hearing) must show **"Bulk defendant"**
in place of the defendant name, with an empty case reference (CAD-979 wireframes,
backend ticket CAD-2095).

Before this change, on `team/civil-bulk`:

- `StandardPublicCourtListTemplateAssembler` set the bulk row's surname to
  `"<numberOfGroupCases> Defendants"` (for example "1000 Defendants") and left the Welsh
  surname empty, so the Welsh half of bilingual lists printed nothing for the bulk row.
- `AlphabeticalCourtListService` printed `"<numberOfGroupCases> DEFENDANTS"`.

## Scope

Backend only, in `cpp-context-listing`, `listing-query-api`. No contract, schema,
event, command or viewstore change: the payload fields are the same, only their values
for the bulk row change.

One listing change covers all the lists in the story, because every list takes its
defendant name from these two classes:

| List (CAD-979) | How it is produced | Listing code |
|---|---|---|
| Alphabetical | PDF from listing `/courtlist` | `AlphabeticalCourtListService` |
| Public, Standard, Bench | PDF via progression `/courtlist`, data from listing | `StandardPublicCourtListTemplateAssembler` |
| Online Public, Ushers | rendered by `cp-court-list-publishing-service` from progression `courtlistdata`, which copies listing `courtlistpayload` (`listing.search.court.list.payload`) | `StandardPublicCourtListTemplateAssembler` (same `buildCourtListData` route) |

## Non-goals

- **Templates.** The Docmosis templates live in `cpp-context-system-doc-generator`.
  They print the name fields as given, so no template change is needed for the name.
  The Bench/Standard template printed a bare `URN:` label for an empty case number;
  that is fixed separately in `cpp-context-system-doc-generator` `dev/CAD-979`.
- **Case reference rule.** The bulk row's case number is already empty
  (`isGroupMaster`, unchanged).
- **Welsh wording.** The Welsh surname is set to the English "Bulk defendant" so the
  bilingual lists are no longer blank; the Welsh translation is an open question for
  the business (see design.md).
- **Ex-parte scenarios (CAD-979 AC2–AC4).** Not part of this change.

## Spec

[bulk-defendant-on-hearing-lists](specs/spec.md)

## Dependencies

- `cpp-context-system-doc-generator` `dev/CAD-979` (Bench/Standard `URN:` label) for
  the Bench and Standard lists to match the wireframes exactly. This change does not
  depend on it to deploy; without it the bulk row on those two lists shows "URN:" with
  no value.
- No UI change.
