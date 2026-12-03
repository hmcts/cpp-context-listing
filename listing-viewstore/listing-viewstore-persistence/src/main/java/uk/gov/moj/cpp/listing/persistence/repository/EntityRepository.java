package uk.gov.moj.cpp.listing.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

/**
 * Same name, same calls as DeltaSpike Data's {@code org.apache.deltaspike.data.api.EntityRepository},
 * on Spring Data JPA — so the repositories and their ~250 call sites keep compiling unchanged.
 *
 * <p>Spring Data already provides, with DeltaSpike's names, everything listing calls; these differ in
 * meaning or name and are adapted:
 * <ul>
 *     <li>{@link #findBy(Object)} — DeltaSpike returns the entity or {@code null}; Spring Data's
 *     {@code findById} returns an {@code Optional}.</li>
 *     <li>{@link #remove(Object)} — DeltaSpike's name for Spring Data's {@code delete}.</li>
 *     <li>{@code save} — DeltaSpike persists a new entity and returns the same (now managed) instance;
 *     Spring Data would merge it. {@link DeltaSpikeJpaRepository} (the repository base class) restores
 *     DeltaSpike's rule.</li>
 *     <li>{@link #clear()} — from DeltaSpike's {@code EntityManagerDelegate} (which some repositories also
 *     extended); implemented by {@link DeltaSpikeJpaRepository} as {@code EntityManager#clear()}.</li>
 * </ul>
 */
@NoRepositoryBean
public interface EntityRepository<E, PK> extends JpaRepository<E, PK> {

    default E findBy(final PK primaryKey) {
        return findById(primaryKey).orElse(null);
    }

    default void remove(final E entity) {
        delete(entity);
    }

    void clear();
}
