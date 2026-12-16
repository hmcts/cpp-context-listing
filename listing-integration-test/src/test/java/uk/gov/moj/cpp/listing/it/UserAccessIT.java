package uk.gov.moj.cpp.listing.it;

import static java.text.MessageFormat.format;
import static java.util.UUID.randomUUID;
import static org.apache.http.HttpStatus.SC_FORBIDDEN;
import static org.apache.http.HttpStatus.SC_OK;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static uk.gov.moj.cpp.listing.utils.PropertyUtil.getBaseUri;
import static uk.gov.moj.cpp.listing.utils.PropertyUtil.readConfig;
import static uk.gov.moj.cpp.listing.utils.WireMockStubUtils.setupAsUnauthorisedUser;
import static uk.gov.moj.cpp.listing.utils.WireMockStubUtils.setupLoggedInUserPermission;

import uk.gov.moj.cpp.listing.it.util.ItClock;
import uk.gov.moj.cpp.listing.steps.ListCourtHearingSteps;
import uk.gov.moj.cpp.listing.steps.data.HearingsData;

import java.util.UUID;

import javax.ws.rs.core.Response;

import org.junit.jupiter.api.Test;

@SuppressWarnings({"squid:S1607"})
public class UserAccessIT extends AbstractIT {

    private static final String MEDIA_TYPE_SEARCH_HEARINGS_JSON = "application/vnd.listing.search.hearings+json";

    @Test
    public void testUnauthorisedUserCanNotListHearing() {
        setupAsUnauthorisedUser(USER_ID_VALUE);
        HearingsData hearingsData = HearingsData.hearingsData();

        final ListCourtHearingSteps listCourtHearingSteps = new ListCourtHearingSteps(hearingsData);
        listCourtHearingSteps.whenCaseIsSubmittedForListingByUnauthorisedUser();

    }

    @Test
    public void shouldAllowUserWithOnlyBulkResultingPermissionToSearchHearings() {
        final UUID userId = randomUUID();
        setupAsUnauthorisedUser(userId);
        setupLoggedInUserPermission(userId, "Bulk resulting for Enforcement", "Home page link");

        assertThat(searchHearings(userId).getStatus(), is(SC_OK));
    }

    @Test
    public void shouldForbidUserWithoutGroupOrBulkResultingPermissionFromSearchingHearings() {
        final UUID userId = randomUUID();
        setupAsUnauthorisedUser(userId);
        setupLoggedInUserPermission(userId, "Some other object", "Some other action");

        assertThat(searchHearings(userId).getStatus(), is(SC_FORBIDDEN));
    }

    @Test
    public void shouldAllowUserWithOnlyBulkResultingPermissionToRangeSearchHearings() {
        final UUID userId = randomUUID();
        setupAsUnauthorisedUser(userId);
        setupLoggedInUserPermission(userId, "Bulk resulting for Enforcement", "Home page link");

        assertThat(rangeSearchHearings(userId).getStatus(), is(SC_OK));
    }

    @Test
    public void shouldForbidUserWithoutGroupOrBulkResultingPermissionFromRangeSearchingHearings() {
        final UUID userId = randomUUID();
        setupAsUnauthorisedUser(userId);
        setupLoggedInUserPermission(userId, "Some other object", "Some other action");

        assertThat(rangeSearchHearings(userId).getStatus(), is(SC_FORBIDDEN));
    }

    // GET /hearings/ is listing.search.hearings; /hearings/range-search is a different action with its own access rule
    private Response searchHearings(final UUID userId) {
        final String url = String.format("%s/%s", getBaseUri(),
                format(readConfig().getProperty("listing.search.hearings.by.allocated.court-centre-id.search-date"),
                        ALLOCATED, randomUUID(), ItClock.today()));
        return restClient.query(url, MEDIA_TYPE_SEARCH_HEARINGS_JSON, getLoggedInHeader(userId));
    }

    private Response rangeSearchHearings(final UUID userId) {
        final String url = String.format("%s/%s", getBaseUri(),
                format(readConfig().getProperty("listing.range.search.hearings"), randomUUID(), ALLOCATED));
        return restClient.query(url, MEDIA_TYPE_SEARCH_HEARINGS_JSON, getLoggedInHeader(userId));
    }
}
