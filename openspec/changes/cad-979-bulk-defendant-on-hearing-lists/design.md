# Design: "Bulk defendant" on hearing lists

## Current shape (before)

```
listing.search.court.list / listing.search.court.list.payload
  └─ buildCourtListData
       ├─ ALPHABETICAL → AlphabeticalCourtListService.getDefendantFullName
       │     isGroupProceedings && isGroupMaster → "<numberOfGroupCases> DEFENDANTS"
       └─ PUBLIC / STANDARD / BENCH / ONLINE_PUBLIC / USHERS
             → StandardPublicCourtListTemplateAssembler.setDefendantDetails
                 isGroupProceedings && isGroupMaster → surname = "<numberOfGroupCases> Defendants"
                                                       (no first name, Welsh surname, organisation name,
                                                        DOB or address)
```

`isGroupProceedings` and `numberOfGroupCases` come from the hearing; `isGroupMaster`
from the listed case. The bulk row's case number is already empty
(`caseRestricted || isGroupMaster`).

## Change

1. `StandardPublicCourtListTemplateAssembler.setDefendantDetails`: for
   `isGroupProceedings && isGroupMaster`, set `surname` **and** `welshSurname` to
   `"Bulk defendant"` (constant `BULK_DEFENDANT`). The `NUMBER_OF_GROUP_CASES`
   constant is no longer used and is removed.
2. `AlphabeticalCourtListService.getDefendantFullName`: for
   `isGroupProceedings && isGroupMaster`, return `"Bulk defendant"`. The
   `numberOfGroupCases` value and parameter are no longer used and are removed from
   `getAlphabeticalListDefendantFromListedCase`, `getAlphabeticalListDefendant` and
   `getDefendantFullName` (all private).

Everything else about the bulk row is unchanged: no first name, organisation name,
date of birth, age or address; empty case number; offences, counsels and reporting
restrictions as before.

## Why setting `welshSurname`

The bilingual templates (`PublicCourtListEnglishWelsh`,
`OnlinePublicCourtListEnglishWelsh`) print `welshSurname` in the Welsh half. Before
this change it was not set for the bulk row, so the Welsh half showed an empty name.

## Open questions

- **Welsh wording** for "Bulk defendant": not given in the story. The English text is
  used in both halves until the business supplies it; it is one constant.
- **Member cases**: not verified here that a group hearing's listing payload carries
  only the lead (group master) case. The existing behaviour is unchanged by this change.

## Validation

- Unit tests (listing-query-api), see tasks.md.
- PDFs rendered locally with the `team/civil-t3` doc-generator templates (Docmosis
  4.7.1 + LibreOffice) from bulk-shaped payloads: Alphabetical, Public, Public
  English/Welsh, Online Public, Online Public English/Welsh, Bench, Standard and Ushers
  all show "Bulk defendant" with an empty case reference.
