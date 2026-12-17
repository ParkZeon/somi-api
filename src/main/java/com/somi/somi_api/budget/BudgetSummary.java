package com.somi.somi_api.budget;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.somi.somi_api.data.Freshness;

/**
 * What budget_month_summary returns (serialized to JSON for Claude). Amounts are THB unless named Usd.
 * freshness says how old the newest expense is; when it is stale, todaySpent is null (unknown, not zero).
 * Totals follow the dashboard's monthTotals(): fixed costs count only when ticked done, debt counts in full.
 */
public record BudgetSummary(
        String month,
        BigDecimal incomeThb,
        BigDecimal incomeUsd,
        BigDecimal expensesThb,
        BigDecimal fixedPaidThb,
        BigDecimal debtThb,
        BigDecimal totalOutThb,
        BigDecimal netThb,
        int expenseCount,
        Map<String, BigDecimal> expensesByWallet,
        int dailyCap,
        String today,
        BigDecimal todaySpent,
        List<String> daysOverCap,
        BigDecimal transitThb,
        int undatedExpenses,
        List<Line> topExpenses,
        Freshness freshness) {

    public record Line(String date, String name, BigDecimal amount, String wallet) {
    }
}
