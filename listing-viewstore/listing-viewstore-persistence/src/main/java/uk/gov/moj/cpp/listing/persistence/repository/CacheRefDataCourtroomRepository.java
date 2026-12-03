package uk.gov.moj.cpp.listing.persistence.repository;

import uk.gov.moj.cpp.listing.persistence.entity.CacheRefDataCourtroom;

import java.util.UUID;

import uk.gov.moj.cpp.listing.persistence.repository.EntityRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface CacheRefDataCourtroomRepository extends EntityRepository<CacheRefDataCourtroom, UUID> {

    @Modifying
    @Query("delete from CacheRefDataCourtroom")
    void deleteAll();
}
