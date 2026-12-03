package uk.gov.moj.cpp.listing.persistence.repository;

import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.SingularAttribute;

import org.springframework.data.jpa.repository.support.JpaEntityInformation;
import org.springframework.data.jpa.repository.support.SimpleJpaRepository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DeltaSpike Data 1.9.6's {@code save}, rule for rule ({@code EntityRepositoryHandler.save} +
 * {@code CdiQueryInvocationContext.isNew}), so callers see the same behaviour as on WildFly:
 * <ol>
 *     <li>entity has a {@code @Version}: new when the version is null;</li>
 *     <li>otherwise new when the id is null;</li>
 *     <li>otherwise new when the entity manager does not hold it <b>and</b> {@code SELECT COUNT(e) ...
 *     WHERE e.<id> = :id} finds no row;</li>
 *     <li>new → {@code persist(entity)} and return <b>the same instance</b> (now managed); otherwise
 *     {@code merge}.</li>
 * </ol>
 * Installed for every repository as the Spring Data repository base class
 * ({@code PersistenceConfiguration}). Spring Data's own {@code save} merges any entity with a non-null
 * assigned id, so the caller's
 * instance stays detached — code that edits the instance after saving it would silently lose the edit
 * (caught by {@code PersistenceTestsIT.shouldlUpdateNoteDescription}).
 */
public class DeltaSpikeJpaRepository<E, PK> extends SimpleJpaRepository<E, PK> {

    private final EntityManager entityManager;

    public DeltaSpikeJpaRepository(final JpaEntityInformation<E, ?> entityInformation, final EntityManager entityManager) {
        super(entityInformation, entityManager);
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public <S extends E> S save(final S entity) {
        if (isNew(entity)) {
            entityManager.persist(entity);
            return entity;
        }
        return entityManager.merge(entity);
    }

    /** DeltaSpike {@code EntityManagerDelegate#clear()}: detaches every managed entity. */
    public void clear() {
        entityManager.clear();
    }

    private boolean isNew(final Object entity) {
        final EntityType<?> type = entityManager.getMetamodel().entity(entity.getClass());
        if (type.hasVersionAttribute()) {
            final SingularAttribute<?, ?> version = type.getSingularAttributes().stream()
                    .filter(SingularAttribute::isVersion).findFirst().orElseThrow();
            return valueOf(entity, version) == null;
        }
        final Object id = entityManager.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(entity);
        if (id == null) {
            return true;
        }
        return !entityManager.contains(entity) && countById(entity, type) == 0L;
    }

    private long countById(final Object entity, final EntityType<?> type) {
        final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        final CriteriaQuery<Long> query = cb.createQuery(Long.class);
        final Root<?> root = query.from(entity.getClass());
        final List<Predicate> idEquals = new ArrayList<>();
        for (final SingularAttribute<?, ?> idAttribute : idAttributes(type)) {
            idEquals.add(cb.equal(root.get(idAttribute.getName()), valueOf(entity, idAttribute)));
        }
        query.select(cb.count(root)).where(idEquals.toArray(new Predicate[0]));
        return entityManager.createQuery(query).getSingleResult();
    }

    private static List<SingularAttribute<?, ?>> idAttributes(final EntityType<?> type) {
        if (type.hasSingleIdAttribute()) {
            return List.of(type.getId(type.getIdType().getJavaType()));
        }
        return new ArrayList<>(type.getIdClassAttributes());
    }

    private static Object valueOf(final Object entity, final SingularAttribute<?, ?> attribute) {
        final Member member = attribute.getJavaMember();
        try {
            if (member instanceof Field field) {
                field.setAccessible(true);
                return field.get(entity);
            }
            final Method getter = (Method) member;
            getter.setAccessible(true);
            return getter.invoke(entity);
        } catch (final ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot read " + attribute.getName() + " of " + entity.getClass(), e);
        }
    }
}
