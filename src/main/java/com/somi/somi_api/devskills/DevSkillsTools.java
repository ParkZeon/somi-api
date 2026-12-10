package com.somi.somi_api.devskills;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import com.somi.somi_api.PlainTextResultConverter;

/** MCP tool over the dev-skills dashboard. */
@Component
public class DevSkillsTools {

    private final DevSkillsService devSkills;

    public DevSkillsTools(DevSkillsService devSkills) {
        this.devSkills = devSkills;
    }

    @Tool(name = "dev_skills_status", resultConverter = PlainTextResultConverter.class,
          description = "Where the boss's dev-skills roadmap stands today: the current chapter, overdue milestones, "
                  + "the next 3 milestones, milestones done vs total, days to the deadline, and the target job's "
                  + "readiness score (self-assessed, scored requirements only) with the items still marked gap. "
                  + "Read-only.")
    public DevSkillsService.Status devSkillsStatus() {
        return devSkills.status();
    }
}
