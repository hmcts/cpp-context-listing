package uk.gov.moj.cpp.hearing.json.schema.event;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.io.Serializable;
import java.lang.Object;
import java.lang.Override;
import java.util.UUID;
import uk.gov.justice.domain.annotation.Event;

@Event("public.hearing.defence-counsel-removed")
public class DefenceCounselRemoved implements Serializable {
  private static final long serialVersionUID = 323445667040962997L;

  private final UUID hearingId;

  private final UUID id;

  @JsonCreator
  public DefenceCounselRemoved(final UUID hearingId, final UUID id) {
    this.hearingId = hearingId;
    this.id = id;
  }

  public UUID getHearingId() {
    return hearingId;
  }

  public UUID getId() {
    return id;
  }

  public static Builder defenceCounselRemoved() {
    return new uk.gov.moj.cpp.hearing.json.schema.event.DefenceCounselRemoved.Builder();
  }

  @Override
  public boolean equals(final Object obj) {
    if (this == obj) return true;
    if (obj == null || getClass() != obj.getClass()) return false;
    final uk.gov.moj.cpp.hearing.json.schema.event.DefenceCounselRemoved that = (uk.gov.moj.cpp.hearing.json.schema.event.DefenceCounselRemoved) obj;

    return java.util.Objects.equals(this.hearingId, that.hearingId) &&
    java.util.Objects.equals(this.id, that.id);
  }

  @Override
  public int hashCode() {
    return java.util.Objects.hash(hearingId, id);}

  public static class Builder {
    private UUID hearingId;

    private UUID id;

    public Builder withHearingId(final UUID hearingId) {
      this.hearingId = hearingId;
      return this;
    }

    public Builder withId(final UUID id) {
      this.id = id;
      return this;
    }

    public Builder withValuesFrom(final DefenceCounselRemoved defenceCounselRemoved) {
      this.hearingId = defenceCounselRemoved.getHearingId();
      this.id = defenceCounselRemoved.getId();
      return this;
    }

    public DefenceCounselRemoved build() {
      return new uk.gov.moj.cpp.hearing.json.schema.event.DefenceCounselRemoved(hearingId, id);
    }
  }
}
