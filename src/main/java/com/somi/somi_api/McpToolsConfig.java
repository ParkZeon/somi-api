package com.somi.somi_api;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.somi.somi_api.budget.BudgetTools;
import com.somi.somi_api.devskills.DevSkillsTools;
import com.somi.somi_api.jobs.JobApplicationsTools;
import com.somi.somi_api.notes.DailyNoteTools;
import com.somi.somi_api.wishlist.WishlistTools;

/** Registers @Tool methods with the MCP server. Add new tool beans here. */
@Configuration
public class McpToolsConfig {

    @Bean
    ToolCallbackProvider somiTools(DailyNoteTools dailyNoteTools, BudgetTools budgetTools,
            WishlistTools wishlistTools, DevSkillsTools devSkillsTools, JobApplicationsTools jobApplicationsTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(dailyNoteTools, budgetTools, wishlistTools, devSkillsTools, jobApplicationsTools)
                .build();
    }
}
