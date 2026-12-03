package uk.gov.justice.hearing.courts;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.io.Serializable;
import java.lang.Object;
import java.lang.Override;
import java.util.List;
import java.util.UUID;
import uk.gov.justice.domain.annotation.Event;

@Event("public.hearing.offences-removed-from-existing-hearing")
public class SelectedOffencesRemovedFromExistingHearing implements Serializable {
  private static final long serialVersionUID = -632042713288324067L;

  private final UUID hearingId;

  private final List<UUID> offenceIds;

  @JsonCreator
  public SelectedOffencesRemovedFromExistingHearing(final UUID hearingId, final List<UUID> offenceIds) {
    this.hearingId = hearingId;
    this.offenceIds = offenceIds;
  }

  public UUID getHearingId() {
    return hearingId;
  }

  public List<UUID> getOffenceIds() {
    return offenceIds;
  }

  public static Builder selectedOffencesRemovedFromExistingHearing() {
    return new uk.gov.justice.hearing.courts.SelectedOffencesRemovedFromExistingHearing.Builder();
  }

  @Override
  public boolean equals(final Object obj) {
    if (this == obj) return true;
    if (obj == null || getClass() != obj.getClass()) return false;
    final uk.gov.justice.hearing.courts.SelectedOffencesRemovedFromExistingHearing that = (uk.gov.justice.hearing.courts.SelectedOffencesRemovedFromExistingHearing) obj;

    return java.util.Objects.equals(this.hearingId, that.hearingId) &&
    java.util.Objects.equals(this.offenceIds, that.offenceIds);
  }

  @Override
  public int hashCode() {
    return java.util.Objects.hash(hearingId, offenceIds);}

  public static class Builder {
    private UUID hearingId;

    private List<UUID> offenceIds;

    public Builder withHearingId(final UUID hearingId) {
      this.hearingId = hearingId;
      return this;
    }

    public Builder withOffenceIds(final List<UUID> offenceIds) {
      this.offenceIds = offenceIds;
      return this;
    }

    public Builder withValuesFrom(final SelectedOffencesRemovedFromExistingHearing selectedOffencesRemovedFromExistingHearing) {
      this.hearingId = selectedOffencesRemovedFromExistingHearing.getHearingId();
      this.offenceIds = selectedOffencesRemovedFromExistingHearing.getOffenceIds();
      return this;
    }

    public SelectedOffencesRemovedFromExistingHearing build() {
      return new uk.gov.justice.hearing.courts.SelectedOffencesRemovedFromExistingHearing(hearingId, offenceIds);
    }
  }
}
