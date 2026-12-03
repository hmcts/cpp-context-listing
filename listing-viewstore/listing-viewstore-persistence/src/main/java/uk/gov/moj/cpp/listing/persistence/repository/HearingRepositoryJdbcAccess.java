package uk.gov.moj.cpp.listing.persistence.repository;

import uk.gov.moj.cpp.listing.persistence.repository.courtlist.HearingJdbcRepository;

/**
 * Spring Data fragment: lets {@link HearingRepository}'s default methods reach the JDBC repository
 * that the DeltaSpike abstract class used to hold in an injected field. Implemented by
 * {@link HearingRepositoryImpl}.
 */
public interface HearingRepositoryJdbcAccess {

    HearingJdbcRepository hearingJdbcRepository();
}
