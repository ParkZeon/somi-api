package com.somi.somi_api.budget;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.somi.somi_api.data.SomiDataException;
import com.somi.somi_api.data.SomiDataReader;

/**
 * BOSS WRITES THESE (milestone 2 hand-written piece).
 *
 * Pattern for each test (Arrange - Act - Assert):
 *   1. Arrange: write a small fake budget file with serviceWith("""{ ...json... }""")
 *   2. Act:     var s = service.summarize("2026-11");
 *   3. Assert:  assertThat(s.expensesThb()).isEqualByComparingTo("150");
 *
 * Rules the service follows (see BudgetService / monthTotals() in monthly-overview.html):
 *   - expensesThb = sum of every expense; blank or non-numeric amounts count as 0
 *   - fixedPaidThb counts only fixed rows with "done": true; debtThb counts every debt row
 *   - totalOutThb = expenses + fixedPaid + debt; netThb = incomeThb - totalOut
 *   - daily cap: transit names (BTS, MRT, rabbit, รถไฟฟ้า...) are exempt; undated rows are only counted
 *
 * Remove @Disabled from a test once you have written it. Run with: ./mvnw test -Dtest=BudgetServiceTest
 */
class BudgetServiceTest {

    @TempDir
    Path root;

    // "Today" is pinned to 2026-11-27 so the results never depend on when the test runs.
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-27T05:00:00Z"), ZoneOffset.UTC);

    /** Writes json as the budget file in a temp SOMI-OS folder and returns a service that reads it. */
    private BudgetService serviceWith(String json) throws Exception {
        Path f = root.resolve(BudgetService.FILE);
        Files.createDirectories(f.getParent());
        Files.writeString(f, json);
        return new BudgetService(new SomiDataReader(root), clock);
    }

    @Test
    @Disabled("boss writes this")
    void sumsExpensesFixedAndDebtIntoNet() throws Exception {
        // Arrange: one month "2026-11" with income 1000, two expenses (e.g. 100 and 50),
        //          one fixed row done=true and one done=false, and one debt row.
        // Act:     summarize("2026-11")
        // Assert:  expensesThb, fixedPaidThb (only the done row), debtThb, totalOutThb and netThb
    }

    @Test
    @Disabled("boss writes this")
    void transitIsExemptFromTheDailyCap() throws Exception {
        // Arrange: dailyCap 300; on 2026-11-27 a "BTS" expense of 200 and a "Food" expense of 150;
        //          on 2026-11-26 a "Food" expense of 400.
        // Act:     summarize(null)   (null = current month, which the clock says is 2026-11)
        // Assert:  todaySpent is 150, transitThb is 200, daysOverCap contains only "2026-11-26"
    }

    @Test
    @Disabled("boss writes this")
    void unknownMonthAndBadInputAreErrors() throws Exception {
        // Arrange: a file that only has month "2026-11"
        // Assert:  summarize("2026-12") throws SomiDataException whose message lists the months in the file
        //          summarize("Nov 2026") throws IllegalArgumentException
        // Hint:    assertThatThrownBy(() -> service.summarize("2026-12"))
        //              .isInstanceOf(SomiDataException.class).hasMessageContaining("2026-11");
    }
}
