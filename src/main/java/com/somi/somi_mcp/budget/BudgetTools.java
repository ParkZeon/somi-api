package com.somi.somi_mcp.budget;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.somi.somi_mcp.PlainTextResultConverter;

/** MCP tool over the budget dashboard. */
@Component
public class BudgetTools {

    private final BudgetService budget;

    public BudgetTools(BudgetService budget) {
        this.budget = budget;
    }

    @Tool(name = "budget_month_summary", resultConverter = PlainTextResultConverter.class,
          description = "Spending summary for one month of the boss's budget: income, variable expenses, paid fixed "
                  + "costs, debt payments, total out and net; expenses by wallet; today's spend, the daily cap and "
                  + "days over it (transit fares are exempt from the cap); the 5 largest expenses. "
                  + "Amounts are THB unless the field name ends in Usd. The freshness field gives the date of the newest "
                  + "expense: always state it as 'as of <date>', and if freshness.stale is true say the data may be "
                  + "out of date (todaySpent is null then, meaning unknown, not zero). Read-only.")
    public BudgetSummary budgetMonthSummary(
            @ToolParam(description = "Month as YYYY-MM. Omit for the current month.", required = false)
            String month) {
        return budget.summarize(month);
    }
}
