# Tasks: CAD-979 Bulk defendant on hearing lists

## Implementation

- [x] `StandardPublicCourtListTemplateAssembler.setDefendantDetails`: bulk row surname and
      Welsh surname = "Bulk defendant"; remove unused `NUMBER_OF_GROUP_CASES`
- [x] `AlphabeticalCourtListService.getDefendantFullName`: bulk row = "Bulk defendant";
      remove unused `numberOfGroupCases` parameter

## Tests (unit, changed first and watched failing)

- [x] `PublicCourtListAssemblerTest.shouldBuildDataForBulkCasePublicCourtList`:
      surname and Welsh surname "Bulk defendant", case number empty
- [x] `AlphabeticalCourtListServiceTest.shouldBuildDataForBulkCaseWithOnlyGroupMasterCaseInAlphabeticalList`:
      "Bulk defendant", case reference empty
- [x] `AlphabeticalCourtListServiceTest.shouldBuildDataForBulkCaseWithGroupMasterCaseAndAnotherRemovedGroupCaseInAlphabeticalList`:
      bulk row "Bulk defendant"; the removed case keeps its name and case reference
- [x] `listing-query-api` module suite green (161 run, 0 failures)

## Validation

- [x] PDFs rendered locally from bulk-shaped payloads with the `team/civil-t3` doc-generator
      templates; all eight list layouts show "Bulk defendant" with an empty case reference
- [x] Bench/Standard bare `URN:` label fixed in `cpp-context-system-doc-generator` `dev/CAD-979`

## Still to do

- [ ] Welsh wording for "Bulk defendant" (business)
- [ ] Confirm a group hearing's listing payload carries only the group master case
- [ ] QA on an environment against the CAD-979 wireframes
