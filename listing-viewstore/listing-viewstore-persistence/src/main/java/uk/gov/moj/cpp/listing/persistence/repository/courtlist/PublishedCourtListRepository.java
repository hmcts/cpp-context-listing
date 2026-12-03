package uk.gov.moj.cpp.listing.persistence.repository.courtlist;

import uk.gov.moj.cpp.listing.persistence.repository.EntityRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PublishedCourtListRepository
        extends EntityRepository<PublishedCourtList, PublishedCourtListPrimaryKey> {

}
