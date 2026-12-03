package uk.gov.justice.listing.commands;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.io.Serializable;

public class DeleteHearing implements Serializable {
  private static final long serialVersionUID = 9114249499129258962L;

  @JsonCreator
  public DeleteHearing() {
  }

  public static Builder deleteHearing() {
    return new uk.gov.justice.listing.commands.DeleteHearing.Builder();
  }

  public static class Builder {
    public Builder withValuesFrom(final DeleteHearing deleteHearing) {
      return this;
    }

    public DeleteHearing build() {
      return new uk.gov.justice.listing.commands.DeleteHearing();
    }
  }
}
