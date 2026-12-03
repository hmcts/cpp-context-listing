package uk.gov.justice.listing.courts;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.io.Serializable;
import java.lang.Object;
import java.lang.Override;
import java.util.List;

public class UpdateHearingsForListing implements Serializable {
  private static final long serialVersionUID = -2582361536581928800L;

  private final List<UpdateHearingForListingWithId> hearings;

  @JsonCreator
  public UpdateHearingsForListing(final List<UpdateHearingForListingWithId> hearings) {
    this.hearings = hearings;
  }

  public List<UpdateHearingForListingWithId> getHearings() {
    return hearings;
  }

  public static Builder updateHearingsForListing() {
    return new uk.gov.justice.listing.courts.UpdateHearingsForListing.Builder();
  }

  @Override
  public boolean equals(final Object obj) {
    if (this == obj) return true;
    if (obj == null || getClass() != obj.getClass()) return false;
    final uk.gov.justice.listing.courts.UpdateHearingsForListing that = (uk.gov.justice.listing.courts.UpdateHearingsForListing) obj;

    return java.util.Objects.equals(this.hearings, that.hearings);
  }

  @Override
  public int hashCode() {
    return java.util.Objects.hash(hearings);}

  public static class Builder {
    private List<UpdateHearingForListingWithId> hearings;

    public Builder withHearings(final List<UpdateHearingForListingWithId> hearings) {
      this.hearings = hearings;
      return this;
    }

    public Builder withValuesFrom(final UpdateHearingsForListing updateHearingsForListing) {
      this.hearings = updateHearingsForListing.getHearings();
      return this;
    }

    public UpdateHearingsForListing build() {
      return new uk.gov.justice.listing.courts.UpdateHearingsForListing(hearings);
    }
  }
}
