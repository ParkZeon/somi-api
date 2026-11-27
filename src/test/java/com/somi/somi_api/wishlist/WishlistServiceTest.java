package com.somi.somi_api.wishlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.somi.somi_api.data.SomiDataReader;

class WishlistServiceTest {

    @TempDir
    Path root;

    WishlistService service;

    @BeforeEach
    void setUp() throws Exception {
        Path f = root.resolve(WishlistService.FILE);
        Files.createDirectories(f.getParent());
        Files.writeString(f, """
                {"app":"somi-wishlist","items":[
                  {"id":"a","name":"Desk","status":"idea","priority":"low","budget":4000,"added":"2026-11-20","reviewed":""},
                  {"id":"b","name":"Bench","status":"researching","priority":"high","budget":null,"targetDate":"2026-12","added":"2026-09-01","reviewed":"2026-10-01"},
                  {"id":"c","name":"Vacuum","status":"bought","priority":"high","budget":5000,"actual":3534,"added":"2026-09-01"},
                  {"id":"d","name":"Old idea","status":"dropped","priority":"mid","added":"2026-01-01"}
                ]}
                """);
        Clock clock = Clock.fixed(Instant.parse("2026-11-27T05:00:00Z"), ZoneOffset.UTC);
        service = new WishlistService(new SomiDataReader(root), clock);
    }

    @Test
    void activeIsDefaultAndSortedByPriority() {
        var r = service.list(null);

        assertThat(r.filter()).isEqualTo("active");
        assertThat(r.items()).extracting(WishlistService.View::name).containsExactly("Bench", "Desk");
        assertThat(r.allByStatus()).containsEntry("bought", 1L).containsEntry("dropped", 1L);
    }

    @Test
    void flagsItemsNotReviewedFor30Days() {
        var r = service.list("active");

        assertThat(r.items()).filteredOn(v -> v.name().equals("Bench")).singleElement()
                .extracting(WishlistService.View::dueForReview).isEqualTo(true);   // reviewed 2026-10-01
        assertThat(r.items()).filteredOn(v -> v.name().equals("Desk")).singleElement()
                .extracting(WishlistService.View::dueForReview).isEqualTo(false);  // added 7 days ago
    }

    @Test
    void filtersBySingleStatusAndAll() {
        assertThat(service.list("bought").items()).extracting(WishlistService.View::name).containsExactly("Vacuum");
        assertThat(service.list("all").count()).isEqualTo(4);
    }

    @Test
    void rejectsUnknownStatus() {
        assertThatThrownBy(() -> service.list("wanted"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("wanted");
    }
}
