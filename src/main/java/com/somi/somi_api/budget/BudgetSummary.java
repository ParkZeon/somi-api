package com.somi.somi_api.budget;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * What budget_month_summary returns (serialized to JSON for Claude). Amounts are THB unless named Usd.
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
        List<Line> topExpenses) {

    public record Line(String date, String name, BigDecimal amount, String wallet) {
    }
}
