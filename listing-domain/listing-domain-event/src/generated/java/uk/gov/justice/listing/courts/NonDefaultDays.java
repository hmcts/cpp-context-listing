package uk.gov.justice.listing.courts;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.io.Serializable;
import java.lang.Boolean;
import java.lang.Integer;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.time.ZonedDateTime;

public class NonDefaultDays implements Serializable {
  private static final long serialVersionUID = -2582361536581928800L;

  private final String courtCentreId;

  private final Integer courtRoomId;

  private final String courtScheduleId;

  private final Duration duration;

  private final String oucode;

  private final String roomId;

  private final String session;

  private final ZonedDateTime startTime;

  private final Boolean virtual;

  @JsonCreator
  public NonDefaultDays(final String courtCentreId, final Integer courtRoomId, final String courtScheduleId, final Duration duration, final String oucode, final String roomId, final String session, final ZonedDateTime startTime, final Boolean virtual) {
    this.courtCentreId = courtCentreId;
    this.courtRoomId = courtRoomId;
    this.courtScheduleId = courtScheduleId;
    this.duration = duration;
    this.oucode = oucode;
    this.roomId = roomId;
    this.session = session;
    this.startTime = startTime;
    this.virtual = virtual;
  }

  public String getCourtCentreId() {
    return courtCentreId;
  }

  public Integer getCourtRoomId() {
    return courtRoomId;
  }

  public String getCourtScheduleId() {
    return courtScheduleId;
  }

  public Duration getDuration() {
    return duration;
  }

  public String getOucode() {
    return oucode;
  }

  public String getRoomId() {
    return roomId;
  }

  public String getSession() {
    return session;
  }

  public ZonedDateTime getStartTime() {
    return startTime;
  }

  public Boolean getVirtual() {
    return virtual;
  }

  public static Builder nonDefaultDays() {
    return new uk.gov.justice.listing.courts.NonDefaultDays.Builder();
  }

  @Override
  public boolean equals(final Object obj) {
    if (this == obj) return true;
    if (obj == null || getClass() != obj.getClass()) return false;
    final uk.gov.justice.listing.courts.NonDefaultDays that = (uk.gov.justice.listing.courts.NonDefaultDays) obj;

    return java.util.Objects.equals(this.courtCentreId, that.courtCentreId) &&
    java.util.Objects.equals(this.courtRoomId, that.courtRoomId) &&
    java.util.Objects.equals(this.courtScheduleId, that.courtScheduleId) &&
    java.util.Objects.equals(this.duration, that.duration) &&
    java.util.Objects.equals(this.oucode, that.oucode) &&
    java.util.Objects.equals(this.roomId, that.roomId) &&
    java.util.Objects.equals(this.session, that.session) &&
    java.util.Objects.equals(this.startTime, that.startTime) &&
    java.util.Objects.equals(this.virtual, that.virtual);
  }

  @Override
  public int hashCode() {
    return java.util.Objects.hash(courtCentreId, courtRoomId, courtScheduleId, duration, oucode, roomId, session, startTime, virtual);}

  public static class Builder {
    private String courtCentreId;

    private Integer courtRoomId;

    private String courtScheduleId;

    private Duration duration;

    private String oucode;

    private String roomId;

    private String session;

    private ZonedDateTime startTime;

    private Boolean virtual;

    public Builder withCourtCentreId(final String courtCentreId) {
      this.courtCentreId = courtCentreId;
      return this;
    }

    public Builder withCourtRoomId(final Integer courtRoomId) {
      this.courtRoomId = courtRoomId;
      return this;
    }

    public Builder withCourtScheduleId(final String courtScheduleId) {
      this.courtScheduleId = courtScheduleId;
      return this;
    }

    public Builder withDuration(final Duration duration) {
      this.duration = duration;
      return this;
    }

    public Builder withOucode(final String oucode) {
      this.oucode = oucode;
      return this;
    }

    public Builder withRoomId(final String roomId) {
      this.roomId = roomId;
      return this;
    }

    public Builder withSession(final String session) {
      this.session = session;
      return this;
    }

    public Builder withStartTime(final ZonedDateTime startTime) {
      this.startTime = startTime;
      return this;
    }

    public Builder withVirtual(final Boolean virtual) {
      this.virtual = virtual;
      return this;
    }

    public Builder withValuesFrom(final NonDefaultDays nonDefaultDays) {
      this.courtCentreId = nonDefaultDays.getCourtCentreId();
      this.courtRoomId = nonDefaultDays.getCourtRoomId();
      this.courtScheduleId = nonDefaultDays.getCourtScheduleId();
      this.duration = nonDefaultDays.getDuration();
      this.oucode = nonDefaultDays.getOucode();
      this.roomId = nonDefaultDays.getRoomId();
      this.session = nonDefaultDays.getSession();
      this.startTime = nonDefaultDays.getStartTime();
      this.virtual = nonDefaultDays.getVirtual();
      return this;
    }

    public NonDefaultDays build() {
      return new uk.gov.justice.listing.courts.NonDefaultDays(courtCentreId, courtRoomId, courtScheduleId, duration, oucode, roomId, session, startTime, virtual);
    }
  }
}
