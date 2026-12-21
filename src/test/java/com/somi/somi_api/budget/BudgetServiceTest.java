package com.somi.somi_api.budget;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.somi.somi_api.data.SomiDataException;
import com.somi.somi_api.data.SomiDataReader;

class BudgetServiceTest {

    @TempDir
    Path root;
    // "Today" is pinned to 2026-11-27 so the results never depend on when the test
    // runs.
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-27T05:00:00Z"), ZoneOffset.UTC);

    /**
     * Writes json as the budget file in a temp SOMI-OS folder and returns a service
     * that reads it.
     */
    private BudgetService serviceWith(String json) throws Exception {
        Path f = root.resolve(BudgetService.FILE);
        Files.createDirectories(f.getParent());
        Files.writeString(f, json);
        return new BudgetService(new SomiDataReader(root), clock);
    }

    @Test
    void sumsExpensesFixedAndDebtIntoNet() throws Exception {
        var service = serviceWith("""
                {"app":"somi-monthly-overview","months":[{
                  "label":"2026-11",
                  "income":[{"name":"Salary","amount":"1000","currency":"THB"}],
                  "expenses":[{"name":"Food","amount":"100"},{"name":"Book","amount":"50"}],
                  "fixed":[{"name":"YouTube","amount":"79","done":true},{"name":"Claude","amount":"699","done":false}],
                  "debt":[{"name":"PayLater","amount":"200"}]
                }]}
                """);
        var s = service.summarize("2026-11");
        assertThat(s.expensesThb()).isEqualByComparingTo("150");
        assertThat(s.fixedPaidThb()).isEqualByComparingTo("79");
        assertThat(s.debtThb()).isEqualByComparingTo("200");
        assertThat(s.totalOutThb()).isEqualByComparingTo("429");
        assertThat(s.netThb()).isEqualByComparingTo("571");
    }

    @Test
    void transitIsExemptFromTheDailyCap() throws Exception {
        // Arrange
        var service = serviceWith("""
                {"app":"somi-monthly-overview","dailyCap":300,"months":[{
                  "label":"2026-11",
                  "expenses":[
                    {"name":"BTS","amount":"200","date":"2026-11-27"},
                    {"name":"Food","amount":"150","date":"2026-11-27"},
                    {"name":"Food","amount":"400","date":"2026-11-26"}
                  ]
                }]}
                """);
        // Act
        var s = service.summarize(null);

        // Assert
        assertThat(s.todaySpent()).isEqualByComparingTo("150");
        assertThat(s.transitThb()).isEqualByComparingTo("200");
        assertThat(s.daysOverCap()).containsExactly("2026-11-26");
    }

    @Test
    void unknownMonthAndBadInputAreErrors() throws Exception {
        var service = serviceWith("""
                {"app":"somi-monthly-overview","months":[{
                  "label":"2026-11"
                }]}
                """);

        assertThatThrownBy(() -> service.summarize("2026-12"))
                .isInstanceOf(SomiDataException.class)
                .hasMessageContaining("2026-11");
        assertThatThrownBy(() -> service.summarize("Nov 2026"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void staleCurrentMonthReportsTodaySpentAsUnknown() throws Exception {
        // Today is 2026-11-27; the newest expense is 7 days older.
        var service = serviceWith("""
                {"app":"somi-monthly-overview","months":[{
                  "label":"2026-11",
                  "expenses":[{"name":"Food","amount":"100","date":"2026-11-20"}]
                }]}
                """);

        var s = service.summarize(null);

        assertThat(s.todaySpent()).isNull();
        assertThat(s.freshness().stale()).isTrue();
        assertThat(s.freshness().asOf()).isEqualTo("2026-11-20");
    }
}
