package com.somi.somi_api.jobs;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.somi.somi_api.data.SomiDataReader;
import com.somi.somi_api.jobs.YearReviewFile.Application;

/** The job-application log kept on the Year Review page (tracks the "new job at 30-35K" goal). */
@Service
public class JobApplicationsService {

    static final String APP = "somi-year-review";

    private static final Set<String> STATUSES =
            Set.of("applied", "screening", "interview", "offer", "rejected", "screened_out", "ghosted",
                    "withdrawn");
    private static final Set<String> OPEN = Set.of("applied", "screening", "interview", "offer");

    private final SomiDataReader reader;
    private final Clock clock;

    public JobApplicationsService(SomiDataReader reader, Clock clock) {
        this.reader = reader;
        this.clock = clock;
    }

    public record Result(int year, String filter, int count, Map<String, Long> allByStatus, List<View> applications) {
    }

    public record View(String company, String role, String status, String applied, Long daysSinceApplied,
            String location, Double distanceKm, String commuteTime, Double commuteCost, String url, String note) {
    }

    static String fileFor(int year) {
        return "knowledge/admin/dashboard/year-review-" + year + "/year-review-" + year + "-data.json";
    }

    /** @param status "all" (default), "open" (applied/screening/interview/offer), or one status name */
    public Result list(String status) {
        String filter = status == null || status.isBlank() ? "all" : status.strip().toLowerCase();
        Predicate<Application> keep = switch (filter) {
            case "all" -> a -> true;
            case "open" -> a -> OPEN.contains(a.status());
            default -> {
                if (!STATUSES.contains(filter)) {
                    throw new IllegalArgumentException("Status must be all, open, or one of " + new java.util.TreeSet<>(STATUSES) + ", got: " + status);
                }
                yield a -> filter.equals(a.status());
            }
        };
        LocalDate today = LocalDate.now(clock);
        List<Application> apps = reader.read(fileFor(today.getYear()), APP, YearReviewFile.class).applications();
        apps = apps == null ? List.of() : apps;

        List<View> views = apps.stream()
                .filter(keep)
                .sorted(Comparator.comparing((Application a) -> a.applied() == null ? "" : a.applied()).reversed())
                .map(a -> new View(a.company(), a.role(), a.status(), a.applied(), daysSince(a.applied(), today),
                        a.location(), a.distanceKm(), a.commuteTime(), a.commuteCost(), a.url(), a.note()))
                .toList();
        Map<String, Long> byStatus = apps.stream()
                .collect(Collectors.groupingBy(a -> String.valueOf(a.status()), TreeMap::new, Collectors.counting()));
        return new Result(today.getYear(), filter, views.size(), byStatus, views);
    }

    private static Long daysSince(String iso, LocalDate today) {
        if (iso == null || iso.isBlank()) {
            return null;
        }
        try {
            return ChronoUnit.DAYS.between(LocalDate.parse(iso), today);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
