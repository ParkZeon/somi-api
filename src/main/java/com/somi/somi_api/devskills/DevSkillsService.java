package com.somi.somi_api.devskills;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.somi.somi_api.data.SomiDataReader;
import com.somi.somi_api.devskills.DevSkillsFile.Chapter;
import com.somi.somi_api.devskills.DevSkillsFile.GoalItem;
import com.somi.somi_api.devskills.DevSkillsFile.Group;
import com.somi.somi_api.devskills.DevSkillsFile.Milestone;

/** Where the dev-skills roadmap stands today: current chapter, overdue and next milestones, goal readiness. */
@Service
public class DevSkillsService {

    static final String FILE = "knowledge/dev-skills/dashboard/dev-skills-dashboard/dev-skills-data.json";
    static final String APP = "somi-dev-skills";
    private static final int NEXT_N = 3;

    // Same weights as GOAL_SCORE in dev-skills-dashboard.html.
    private static final Map<String, Double> GOAL_SCORE = Map.of("have", 1.0, "partial", 0.5, "gap", 0.0);

    private final SomiDataReader reader;
    private final Clock clock;

    public DevSkillsService(SomiDataReader reader, Clock clock) {
        this.reader = reader;
        this.clock = clock;
    }

    public record Status(String today, String deadline, Long daysToDeadline, GoalStatus goal,
            ChapterView currentChapter, List<MilestoneView> overdue, List<MilestoneView> next,
            int milestonesDone, int milestonesTotal) {
    }

    /** readinessPct is a self-assessment over the scored groups, not a hiring probability. */
    public record GoalStatus(String company, String role, double readinessPct, List<String> gaps) {
    }

    public record ChapterView(String name, String start, String end, String outcome) {
    }

    public record MilestoneView(String chapter, String name, String date, boolean done) {
    }

    public Status status() {
        DevSkillsFile file = reader.read(FILE, APP, DevSkillsFile.class);
        LocalDate today = LocalDate.now(clock);
        List<Chapter> chapters = file.roadmap() == null ? List.of() : file.roadmap();

        ChapterView current = chapters.stream()
                .filter(c -> within(today, c.start(), c.end()))
                .findFirst()
                .map(c -> new ChapterView(c.name(), c.start(), c.end(), c.outcome()))
                .orElse(null);

        List<MilestoneView> all = chapters.stream()
                .flatMap(c -> (c.milestones() == null ? List.<Milestone>of() : c.milestones()).stream()
                        .map(m -> new MilestoneView(c.name(), m.name(), m.date(), Boolean.TRUE.equals(m.done()))))
                .sorted(Comparator.comparing(m -> m.date() == null ? "~" : m.date()))
                .toList();
        List<MilestoneView> open = all.stream().filter(m -> !m.done()).toList();
        List<MilestoneView> overdue = open.stream().filter(m -> isBefore(m.date(), today)).toList();
        List<MilestoneView> next = open.stream().filter(m -> !isBefore(m.date(), today)).limit(NEXT_N).toList();

        Long daysLeft = parse(file.deadline()) == null ? null : ChronoUnit.DAYS.between(today, parse(file.deadline()));
        return new Status(today.toString(), file.deadline(), daysLeft, goalStatus(file.goal()), current, overdue, next,
                (int) all.stream().filter(MilestoneView::done).count(), all.size());
    }

    static GoalStatus goalStatus(DevSkillsFile.Goal goal) {
        if (goal == null || goal.groups() == null) {
            return null;
        }
        double got = 0;
        double total = 0;
        List<String> gaps = new java.util.ArrayList<>();
        for (Group g : goal.groups()) {
            if (!Boolean.TRUE.equals(g.scored()) || g.items() == null) {
                continue;
            }
            for (GoalItem it : g.items()) {
                double w = it.weight() == null ? 1.0 : it.weight();
                got += w * GOAL_SCORE.getOrDefault(it.status(), 0.0);
                total += w;
                if ("gap".equals(it.status())) {
                    gaps.add(it.name());
                }
            }
        }
        double pct = total == 0 ? 0 : Math.round(got / total * 1000) / 10.0;
        return new GoalStatus(goal.company(), goal.role(), pct, gaps);
    }

    private static boolean within(LocalDate day, String start, String end) {
        LocalDate s = parse(start);
        LocalDate e = parse(end);
        return s != null && e != null && !day.isBefore(s) && !day.isAfter(e);
    }

    private static boolean isBefore(String date, LocalDate today) {
        LocalDate d = parse(date);
        return d != null && d.isBefore(today);
    }

    private static LocalDate parse(String iso) {
        if (iso == null || iso.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(iso);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
