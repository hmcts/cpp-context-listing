package uk.gov.moj.cpp.listing.persistence.repository;

import uk.gov.moj.cpp.listing.persistence.repository.courtlist.HearingJdbcRepository;

import jakarta.inject.Inject;

/**
 * Spring Data fragment implementation for {@link HearingRepositoryJdbcAccess} (picked up by the
 * {@code Impl} naming convention). Holds what used to be HearingRepository's injected field.
 */
public class HearingRepositoryImpl implements HearingRepositoryJdbcAccess {

    @Inject
    private HearingJdbcRepository hearingJdbcRepository;

    @Override
    public HearingJdbcRepository hearingJdbcRepository() {
        return hearingJdbcRepository;
    }
}
