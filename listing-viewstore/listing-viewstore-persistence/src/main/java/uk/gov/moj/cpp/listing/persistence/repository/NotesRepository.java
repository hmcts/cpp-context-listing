package uk.gov.moj.cpp.listing.persistence.repository;

import uk.gov.moj.cpp.listing.persistence.entity.Notes;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import uk.gov.moj.cpp.listing.persistence.repository.EntityRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface NotesRepository extends EntityRepository<Notes, UUID> {

    @Query(value = "select notes from Notes notes where notes.id IN (:ids) ")
    List<Notes> findNotes(@Param("ids") final List<UUID> idList);

    List<Notes> findByCourtRoomIdAndDate(final UUID courtRoomId, final LocalDate date);

    Notes findOptionalById(final UUID noteId);

}
