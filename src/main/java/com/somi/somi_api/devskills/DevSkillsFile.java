package com.somi.somi_api.devskills;

import java.util.List;

import com.somi.somi_api.data.AppDocument;

/** The parts of SOMI-OS knowledge/dev-skills/dashboard/dev-skills-dashboard/dev-skills-data.json the status tool reads. */
public record DevSkillsFile(String app, String deadline, Goal goal, List<Chapter> roadmap) implements AppDocument {

    public record Goal(String company, String role, List<Group> groups) {
    }

    /** Only groups with scored=true count toward the readiness score. */
    public record Group(String name, Boolean scored, List<GoalItem> items) {
    }

    /** status: have | partial | gap. weight defaults to 1. */
    public record GoalItem(String name, Double weight, String status) {
    }

    public record Chapter(String id, String name, String start, String end, String outcome, List<Milestone> milestones) {
    }

    public record Milestone(String id, String name, String date, Boolean done) {
    }
}
