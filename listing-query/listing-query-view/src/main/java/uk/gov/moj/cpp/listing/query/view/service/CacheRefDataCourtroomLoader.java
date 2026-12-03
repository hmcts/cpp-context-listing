package uk.gov.moj.cpp.listing.query.view.service;

import static java.util.UUID.randomUUID;
import static uk.gov.justice.services.messaging.JsonObjects.createObjectBuilder;
import static uk.gov.justice.services.core.annotation.Component.QUERY_API;
import static uk.gov.justice.services.messaging.JsonEnvelope.envelopeFrom;
import static uk.gov.justice.services.messaging.JsonEnvelope.metadataBuilder;

import uk.gov.justice.services.core.annotation.ServiceComponent;
import uk.gov.justice.services.core.requester.Requester;
import uk.gov.justice.services.messaging.Envelope;
import uk.gov.justice.services.messaging.JsonEnvelope;
import uk.gov.moj.cpp.listing.persistence.entity.CacheRefDataCourtroom;
import uk.gov.moj.cpp.listing.persistence.repository.CacheRefDataCourtroomRepository;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import jakarta.inject.Inject;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;

import jakarta.transaction.Transactional;

@SuppressWarnings({"squid:CallToDeprecatedMethod"})
@Component
public class CacheRefDataCourtroomLoader {

    private static final String REFERENCE_DATA_QUERY_COURTROOMS = "referencedata.query.courtrooms";
    public static final String ORGANISATION_UNITS = "organisationunits";
    public static final String COURTROOMS = "courtrooms";

    @Inject
    @ServiceComponent(QUERY_API)
    private Requester requester;

    @Inject
    private CacheRefDataCourtroomRepository cacheRefdataCourtroomRepository;

    // its own transaction: it writes the cache, and the query that triggers it runs read-only (doc/DESIGN.md §5)
    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public int loadCourtRooms() {
        final Set<CacheRefDataCourtroom> allFromRefData = loadDataRoomRefDataService();
        if (allFromRefData.isEmpty()) {
            return 0;
        }

        final Set<CacheRefDataCourtroom> cachedInListing =
                new HashSet<>(cacheRefdataCourtroomRepository.findAll());
        if (cachedInListing.equals(allFromRefData)) {
            return cachedInListing.size();
        }

        cacheRefdataCourtroomRepository.deleteAll();
        cacheRefdataCourtroomRepository.flush();
        cacheRefdataCourtroomRepository.clear();
        saveAll(allFromRefData);
        return allFromRefData.size();
    }

    private Set<CacheRefDataCourtroom> loadDataRoomRefDataService() {
        try {
            final JsonObject queryParameters = createObjectBuilder().build();
            final JsonEnvelope requestEnvelope = envelopeFrom(
                    metadataBuilder()
                            .withName(REFERENCE_DATA_QUERY_COURTROOMS)
                            .withId(randomUUID())
                            .build(),
                    queryParameters);

            final Envelope<JsonObject> response = requester.requestAsAdmin(requestEnvelope, JsonObject.class);

            if (Objects.isNull(response) || Objects.isNull(response.payload()) ||
                    !response.payload().containsKey(ORGANISATION_UNITS)) {
                return Collections.emptySet();
            }

            final JsonArray organizations = response.payload().getJsonArray(ORGANISATION_UNITS);

            return organizations.stream().
                    filter(orgs -> orgs.asJsonObject().containsKey(COURTROOMS)).
                    map(orgs -> orgs.asJsonObject().getJsonArray(COURTROOMS)).
                    flatMap(Collection::stream).
                    map(room -> new CacheRefDataCourtroom(UUID.fromString(room.asJsonObject().getString("id")), room.asJsonObject().getString("courtroomName"))).
                    collect(Collectors.toSet());
        } catch (final Exception e) {
            return Collections.emptySet();
        }
    }

    void saveAll(Collection<CacheRefDataCourtroom> items) {
        items.forEach(b -> cacheRefdataCourtroomRepository.save(b));
    }
}