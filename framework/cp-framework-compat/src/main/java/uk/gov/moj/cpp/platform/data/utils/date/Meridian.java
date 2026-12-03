// From hmcts/cpp-platform-libraries@17.104.4
// cpp-platform-library-utils/cpp-platform-data-utils/cpp-platform-data-utils-service/src/main/java/uk/gov/moj/cpp/platform/data/utils/date/Meridian.java
// ported by tools/migration/port_framework_primitives.py (package renamed,
// JSON-P and JSR-353 module moved to Jakarta, CDI removed, listed patches). Logic unchanged.
package uk.gov.moj.cpp.platform.data.utils.date;

public enum Meridian {
    TWELVE_AM("00"),
    NINE_AM("09"),
    TEN_AM("10"),
    ELEVEN_AM("11"),
    TWELVE_PM("12"),
    ONE_PM("13"),
    TWO_PM("14"),
    THREE_PM("15"),
    FOUR_PM("16"),
    FIVE_PM("17");

    private String value;

    private Meridian(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
