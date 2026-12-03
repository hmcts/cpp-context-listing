package uk.gov.moj.cpp.listing.persistence.repository;

import uk.gov.moj.cpp.listing.persistence.entity.query.CaseByDefendant;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

// Was a DeltaSpike AbstractEntityRepository used only for its entityManager(); now a plain Spring bean
// with the same accessor, so the query method below is unchanged.
@Repository
public class CaseByDefendantRepository {

    @PersistenceContext
    private EntityManager entityManager;

    private EntityManager entityManager() {
        return entityManager;
    }

    private static final String DEFENDANT_IDS = "defendantIds";
    private static final String HEARING_DATE = "hearingDate";
    private static final String CASE_IDS = "caseIds";

    public List<CaseByDefendant> getCasesByDefendantAndHearingDate(
            @Param(CASE_IDS) final List<UUID> caseIds,
            @Param(DEFENDANT_IDS) final List<UUID> defendantIds,
            @Param(HEARING_DATE) final LocalDate hearingDate) {

            return this.entityManager().createNamedQuery(
                    CaseByDefendant.FIND_CASE_BY_DEFENDANT_WITH_CASE_ID, CaseByDefendant.class)
                    .setParameter(DEFENDANT_IDS, defendantIds)
                    .setParameter(HEARING_DATE, hearingDate)
                    .setParameter(CASE_IDS, caseIds)
                    .getResultList();
    }
}