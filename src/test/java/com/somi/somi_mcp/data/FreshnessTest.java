package com.somi.somi_mcp.data;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class FreshnessTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-12-17");

    @Test
    void recentDataIsFresh() {
        // Arrange: the newest date is 2 days before TODAY, mixed with an older one and a blank
        var dates = List.of("2026-12-10", "2026-12-15", "");

        // Act
        var f = Freshness.of(dates, TODAY, 3);

        // Assert
        assertThat(f.asOf()).isEqualTo("2026-12-15");
        assertThat(f.ageDays()).isEqualTo(2L);
        assertThat(f.stale()).isFalse();
        assertThat(f.warning()).isNull();
    }

    @Test
    void oldDataIsStaleAndWarns() {
        // Arrange: the newest date is 7 days before TODAY, mixed with an older one and a blank
        var dates = List.of("2026-12-08", "2026-12-10", "");

        // Act
        var f = Freshness.of(dates, TODAY, 3);

        // Assert
        assertThat(f.asOf()).isEqualTo("2026-12-10");
        assertThat(f.ageDays()).isEqualTo(7L);
        assertThat(f.stale()).isTrue();
        assertThat(f.warning()).isNotNull();
    }

    @Test
    void noDatesMeansUnknownAndStale() {
        // Arrange: an empty list, then a list of only null, blank and "not-a-date"
        var dates = Arrays.asList(null, "", "not-a-date");

        // Act
        var f = Freshness.of(dates, TODAY, 3);

        // Assert
        assertThat(f.asOf()).isNull();
        assertThat(f.ageDays()).isNull();
        assertThat(f.stale()).isTrue();
        assertThat(f.warning()).isNotNull();
        assertThat(Freshness.of(List.of(), TODAY, 3).stale()).isTrue();
    }

    @Test
    void threeDaysIsStillFreshAndFourIsStale() {
        assertThat(Freshness.of(List.of("2026-12-14"), TODAY, 3).stale()).isFalse();
        assertThat(Freshness.of(List.of("2026-12-13"), TODAY, 3).stale()).isTrue();
    }
}
