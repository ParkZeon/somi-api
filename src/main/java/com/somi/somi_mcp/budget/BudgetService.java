package com.somi.somi_mcp.budget;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.somi.somi_mcp.budget.BudgetFile.Entry;
import com.somi.somi_mcp.budget.BudgetFile.Month;
import com.somi.somi_mcp.data.Amounts;
import com.somi.somi_mcp.data.Freshness;
import com.somi.somi_mcp.data.SomiDataException;
import com.somi.somi_mcp.data.SomiDataReader;

/** Month summaries over the budget dashboard's data. Mirrors monthTotals() and dailyCapData() in monthly-overview.html. */
@Service
public class BudgetService {

    static final String FILE = "knowledge/finance/dashboard/finance-tracker/finance-tracker-data.json";
    static final String APP = "somi-monthly-overview";
    static final int DEFAULT_DAILY_CAP = 300;
    private static final int TOP_N = 5;

    // Transit fares are exempt from the daily cap (same regex as TRANSIT_RE in the dashboard).
    private static final Pattern TRANSIT = Pattern.compile("rabbit|แรบบิท|แรบบิต|ราบิท|mrt|bts|รถไฟฟ้า",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private final SomiDataReader reader;
    private final Clock clock;

    public BudgetService(SomiDataReader reader, Clock clock) {
        this.reader = reader;
        this.clock = clock;
    }

    /** @param month "YYYY-MM"; null, blank or "current" means this month */
    public BudgetSummary summarize(String month) {
        YearMonth ym = parseMonth(month);
        BudgetFile file = reader.read(FILE, APP, BudgetFile.class);
        Month m = orEmpty(file.months()).stream()
                .filter(x -> ym.toString().equals(x.label()))
                .findFirst()
                .orElseThrow(() -> new SomiDataException("No budget month " + ym + ". Months in the file: "
                        + orEmpty(file.months()).stream().map(Month::label).collect(Collectors.joining(", "))));
        int cap = file.dailyCap() == null || file.dailyCap() <= 0 ? DEFAULT_DAILY_CAP : file.dailyCap();
        return summarize(m, cap, LocalDate.now(clock));
    }

    BudgetSummary summarize(Month m, int cap, LocalDate today) {
        List<Entry> income = orEmpty(m.income());
        List<Entry> expenses = orEmpty(m.expenses());

        BigDecimal incomeThb = sum(income.stream().filter(e -> !isUsd(e)).toList());
        BigDecimal incomeUsd = sum(income.stream().filter(BudgetService::isUsd).toList());
        BigDecimal expensesThb = sum(expenses);
        BigDecimal fixedPaid = sum(orEmpty(m.fixed()).stream().filter(e -> Boolean.TRUE.equals(e.done())).toList());
        BigDecimal debt = sum(orEmpty(m.debt()));
        BigDecimal totalOut = expensesThb.add(fixedPaid).add(debt);

        Map<String, BigDecimal> byWallet = new LinkedHashMap<>();
        expenses.stream()
                .collect(Collectors.groupingBy(e -> blankTo(e.wallet(), "(no wallet)"),
                        Collectors.reducing(BigDecimal.ZERO, e -> Amounts.parse(e.amount()), BigDecimal::add)))
                .entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .forEach(e -> byWallet.put(e.getKey(), e.getValue()));

        // Daily cap: transit is exempt, undated rows can't be placed on a day.
        BigDecimal transit = BigDecimal.ZERO;
        int undated = 0;
        Map<String, BigDecimal> byDay = new TreeMap<>();
        for (Entry e : expenses) {
            BigDecimal amt = Amounts.parse(e.amount());
            if (amt.signum() == 0) {
                continue;
            }
            if (e.name() != null && TRANSIT.matcher(e.name()).find()) {
                transit = transit.add(amt);
            } else if (e.date() == null || e.date().isBlank()) {
                undated++;
            } else {
                byDay.merge(e.date(), amt, BigDecimal::add);
            }
        }
        BigDecimal capValue = BigDecimal.valueOf(cap);
        List<String> overCap = byDay.entrySet().stream()
                .filter(e -> e.getValue().compareTo(capValue) > 0)
                .map(Map.Entry::getKey)
                .toList();
        boolean thisMonth = YearMonth.from(today).toString().equals(m.label());
        // Freshness comes from the newest dated expense, not the file's mtime (the file can change with no new data).
        List<String> expenseDates = expenses.stream().map(Entry::date).toList();
        Freshness freshness = thisMonth
                ? Freshness.of(expenseDates, today, Freshness.DEFAULT_STALE_AFTER_DAYS)
                : Freshness.ofClosedPeriod(expenseDates, today);
        // A "0 spent today" on stale data means "not logged", not "spent nothing": report unknown instead.
        BigDecimal todaySpent = thisMonth && !freshness.stale()
                ? byDay.getOrDefault(today.toString(), BigDecimal.ZERO) : null;

        List<BudgetSummary.Line> top = expenses.stream()
                .map(e -> new BudgetSummary.Line(e.date(), e.name(), Amounts.parse(e.amount()), e.wallet()))
                .sorted(Comparator.comparing(BudgetSummary.Line::amount).reversed())
                .limit(TOP_N)
                .toList();

        return new BudgetSummary(m.label(), incomeThb, incomeUsd, expensesThb, fixedPaid, debt, totalOut,
                incomeThb.subtract(totalOut), expenses.size(), byWallet, cap,
                thisMonth ? today.toString() : null, todaySpent, overCap, transit, undated, top, freshness);
    }

    YearMonth parseMonth(String month) {
        if (month == null || month.isBlank() || month.equalsIgnoreCase("current")) {
            return YearMonth.now(clock);
        }
        try {
            return YearMonth.parse(month.strip());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Month must be YYYY-MM, got: " + month);
        }
    }

    private static boolean isUsd(Entry e) {
        return "USD".equalsIgnoreCase(e.currency());
    }

    private static BigDecimal sum(List<Entry> entries) {
        return entries.stream().map(e -> Amounts.parse(e.amount())).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String blankTo(String s, String fallback) {
        return s == null || s.isBlank() ? fallback : s;
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }
}
