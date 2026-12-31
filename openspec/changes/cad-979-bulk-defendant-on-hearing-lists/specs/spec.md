# Spec: Bulk defendant on hearing lists

Status: **Implemented on `dev/CAD-979`** (unit-tested, see tasks.md).

## Capability

On the Publish and download hearing lists, the row for a bulk civil case shows
"Bulk defendant" instead of a defendant name, with no case reference.

**Applies to**: the court list data built by `StandardPublicCourtListTemplateAssembler`
(Public, Public English/Welsh, Standard, Bench, Online Public, Online Public
English/Welsh, Ushers) and `AlphabeticalCourtListService` (Alphabetical), for both
`listing.search.court.list` and `listing.search.court.list.payload`.

## Definitions

- **Bulk row**: a listed case with `isGroupMaster == true` in a hearing with
  `isGroupProceedings == true`.

## Rules

1. For a bulk row, the defendant name is "Bulk defendant":
   - assembler: `surname` and `welshSurname` = "Bulk defendant"; `firstName`,
     `organisationName`, `welshOrganisationName`, `dateOfBirth`, `age` and `address`
     not set;
   - alphabetical list: `defendantFullName` = "Bulk defendant".
2. For a bulk row, the case reference is empty (`caseNumber` / `caseReference` = "").
3. The number of cases in the group is not shown.
4. Every other row is unchanged.

## Acceptance criteria

```
Scenario: bulk case on a Public, Standard, Bench, Online Public or Ushers list
  Given a hearing with group proceedings
  And a listed case that is the group master
  When the court list data is built
  Then the defendant surname is "Bulk defendant"
  And the defendant Welsh surname is "Bulk defendant"
  And the case number is empty

Scenario: bulk case on the Alphabetical list
  Given a hearing with group proceedings
  And a listed case that is the group master
  When the alphabetical court list data is built
  Then the defendant full name is "Bulk defendant"
  And the case reference is empty

Scenario: other cases on the same list
  Given a hearing with group proceedings
  And a listed case that is not the group master (for example a case removed from the group)
  When the court list data is built
  Then the defendant name and case reference are shown as before
```
