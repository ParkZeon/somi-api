package com.somi.somi_api.budget;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.somi.somi_api.PlainTextResultConverter;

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
                  + "Amounts are THB unless the field name ends in Usd. Read-only.")
    public BudgetSummary budgetMonthSummary(
            @ToolParam(description = "Month as YYYY-MM. Omit for the current month.", required = false)
            String month) {
        return budget.summarize(month);
    }
}
