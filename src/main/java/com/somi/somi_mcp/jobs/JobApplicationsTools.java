package com.somi.somi_mcp.jobs;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.somi.somi_mcp.PlainTextResultConverter;

/** MCP tool over the job-application log on the Year Review page. */
@Component
public class JobApplicationsTools {

    private final JobApplicationsService jobs;

    public JobApplicationsTools(JobApplicationsService jobs) {
        this.jobs = jobs;
    }

    @Tool(name = "job_applications", resultConverter = PlainTextResultConverter.class,
          description = "The boss's job applications for this year, newest first: company, role, status, date applied "
                  + "and days since, work location, commute (distance km, one-way time HH:MM, cost THB per month), "
                  + "posting URL and notes. Also returns a count per status. Read-only.")
    public JobApplicationsService.Result jobApplications(
            @ToolParam(description = "Filter: 'all' (default), 'open' (applied, screening, interview, offer), or one "
                    + "of applied, screening, interview, offer, rejected, screened_out, ghosted, withdrawn.", required = false)
            String status) {
        return jobs.list(status);
    }
}
