package com.somi.somi_api.devskills;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.somi.somi_api.data.SomiDataReader;

class DevSkillsServiceTest {

    @TempDir
    Path root;

    DevSkillsService service;

    @BeforeEach
    void setUp() throws Exception {
        Path f = root.resolve(DevSkillsService.FILE);
        Files.createDirectories(f.getParent());
        Files.writeString(f, """
                {"app":"somi-dev-skills","deadline":"2026-12-19",
                 "goal":{"company":"ATA IT","role":"Trainee","groups":[
                   {"name":"Required","scored":true,"items":[
                     {"name":"Java","weight":2,"status":"have"},
                     {"name":"SQL","status":"partial"},
                     {"name":"CI/CD","status":"gap"}]},
                   {"name":"Nice to have","scored":false,"items":[{"name":"AWS","status":"gap"}]}]},
                 "roadmap":[
                   {"id":"c1","name":"Week 1","start":"2026-11-17","end":"2026-11-21","milestones":[
                     {"id":"m1","name":"Hello","date":"2026-11-21","done":true},
                     {"id":"m0","name":"Late one","date":"2026-11-20","done":false}]},
                   {"id":"c2","name":"Week 2","start":"2026-11-22","end":"2026-11-28","outcome":"Read tools","milestones":[
                     {"id":"m2","name":"Read tools","date":"2026-11-28","done":false}]},
                   {"id":"c3","name":"Week 3","start":"2026-11-29","end":"2026-12-05","milestones":[
                     {"id":"m3","name":"Write tools","date":"2026-12-05","done":false}]}]}
                """);
        Clock clock = Clock.fixed(Instant.parse("2026-11-27T05:00:00Z"), ZoneOffset.UTC);
        service = new DevSkillsService(new SomiDataReader(root), clock);
    }

    @Test
    void findsCurrentChapterOverdueAndNext() {
        var s = service.status();

        assertThat(s.currentChapter().name()).isEqualTo("Week 2");
        assertThat(s.overdue()).extracting(DevSkillsService.MilestoneView::name).containsExactly("Late one");
        assertThat(s.next()).extracting(DevSkillsService.MilestoneView::name).containsExactly("Read tools", "Write tools");
        assertThat(s.milestonesDone()).isEqualTo(1);
        assertThat(s.milestonesTotal()).isEqualTo(4);
        assertThat(s.daysToDeadline()).isEqualTo(22L);
    }

    @Test
    void readinessUsesWeightsAndScoredGroupsOnly() {
        var g = service.status().goal();

        // (2*1 + 1*0.5 + 1*0) / (2+1+1) = 62.5 %; the unscored AWS gap is ignored
        assertThat(g.readinessPct()).isEqualTo(62.5);
        assertThat(g.gaps()).containsExactly("CI/CD");
    }
}
