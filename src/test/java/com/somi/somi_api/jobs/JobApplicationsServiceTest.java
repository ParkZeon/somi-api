package com.somi.somi_api.jobs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.somi.somi_api.data.SomiDataException;
import com.somi.somi_api.data.SomiDataReader;

class JobApplicationsServiceTest {

    @TempDir
    Path root;

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T05:00:00Z"), ZoneOffset.UTC);

    private JobApplicationsService serviceWith(String json) throws Exception {
        Path f = root.resolve(JobApplicationsService.fileFor(2026));
        Files.createDirectories(f.getParent());
        Files.writeString(f, json);
        return new JobApplicationsService(new SomiDataReader(root), clock);
    }

    @Test
    void newestFirstWithDaysSinceApplied() throws Exception {
        var service = serviceWith("""
                {"app":"somi-year-review","applications":[
                  {"company":"A","status":"applied","applied":"2026-11-20","distanceKm":12.5,"commuteCost":1200},
                  {"company":"B","status":"rejected","applied":"2026-11-27"},
                  {"company":"C","status":"interview","applied":""}
                ]}
                """);

        var r = service.list(null);

        assertThat(r.applications()).extracting(JobApplicationsService.View::company).containsExactly("B", "A", "C");
        assertThat(r.applications().get(0).daysSinceApplied()).isEqualTo(3L);
        assertThat(r.applications().get(2).daysSinceApplied()).isNull();
        assertThat(r.applications().get(1).distanceKm()).isEqualTo(12.5);
        assertThat(r.allByStatus()).containsEntry("applied", 1L).containsEntry("rejected", 1L);
    }

    @Test
    void openFilterDropsClosedOnes() throws Exception {
        var service = serviceWith("""
                {"app":"somi-year-review","applications":[
                  {"company":"A","status":"applied"},{"company":"B","status":"rejected"},{"company":"C","status":"offer"}]}
                """);

        assertThat(service.list("open").applications())
                .extracting(JobApplicationsService.View::company).containsExactlyInAnyOrder("A", "C");
    }

    @Test
    void screenedOutCanBeFilteredAndIsNotOpen() throws Exception {
        var service = serviceWith("""
                {"app":"somi-year-review","applications":[
                  {"company":"A","status":"applied"},{"company":"B","status":"screened_out"}]}
                """);

        assertThat(service.list("screened_out").applications())
                .extracting(JobApplicationsService.View::company).containsExactly("B");
        assertThat(service.list("open").applications())
                .extracting(JobApplicationsService.View::company).containsExactly("A");
    }

    @Test
    void fileWithoutApplicationsGivesEmptyList() throws Exception {
        var service = serviceWith("{\"app\":\"somi-year-review\",\"monthNotes\":[]}");

        assertThat(service.list("all").count()).isZero();
    }

    @Test
    void badStatusAndWrongFileAreErrors() throws Exception {
        var service = serviceWith("{\"app\":\"somi-fitness-dashboard\"}");

        assertThatThrownBy(() -> service.list("hired")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.list("all")).isInstanceOf(SomiDataException.class);
    }
}
