package com.somi.somi_api.wishlist;

import java.math.BigDecimal;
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
import com.somi.somi_api.wishlist.WishlistFile.Item;

/** Lists wishlist items, flagging the ones not reviewed for 30+ days (same rule as the wishlist dashboard). */
@Service
public class WishlistService {

    static final String FILE = "knowledge/finance/dashboard/wishlist-tracker/wishlist-tracker-data.json";
    static final String APP = "somi-wishlist";
    static final int REVIEW_AFTER_DAYS = 30;

    private static final Set<String> STATUSES = Set.of("idea", "researching", "decided", "bought", "dropped");
    private static final Set<String> CLOSED = Set.of("bought", "dropped");
    private static final List<String> PRIORITY_ORDER = List.of("high", "mid", "low");

    private final SomiDataReader reader;
    private final Clock clock;

    public WishlistService(SomiDataReader reader, Clock clock) {
        this.reader = reader;
        this.clock = clock;
    }

    public record Result(String filter, int count, Map<String, Long> allByStatus, List<View> items) {
    }

    public record View(String name, String category, String status, String priority, BigDecimal budget,
            BigDecimal actual, String targetDate, List<String> why, List<String> concerns, String note,
            String lastReviewed, boolean dueForReview) {
    }

    /** @param status "active" (default: not bought/dropped), "all", or one status name */
    public Result list(String status) {
        String filter = status == null || status.isBlank() ? "active" : status.strip().toLowerCase();
        Predicate<Item> keep = switch (filter) {
            case "active" -> i -> !CLOSED.contains(i.status());
            case "all" -> i -> true;
            default -> {
                if (!STATUSES.contains(filter)) {
                    throw new IllegalArgumentException("Status must be active, all, or one of " + new java.util.TreeSet<>(STATUSES) + ", got: " + status);
                }
                yield i -> filter.equals(i.status());
            }
        };
        List<Item> items = reader.read(FILE, APP, WishlistFile.class).items();
        items = items == null ? List.of() : items;
        LocalDate today = LocalDate.now(clock);

        List<View> views = items.stream()
                .filter(keep)
                .sorted(Comparator.comparingInt((Item i) -> priorityRank(i.priority()))
                        .thenComparing(i -> blankLast(i.targetDate())))
                .map(i -> toView(i, today))
                .toList();
        Map<String, Long> byStatus = items.stream()
                .collect(Collectors.groupingBy(i -> String.valueOf(i.status()), TreeMap::new, Collectors.counting()));
        return new Result(filter, views.size(), byStatus, views);
    }

    private static View toView(Item i, LocalDate today) {
        String last = i.reviewed() != null && !i.reviewed().isBlank() ? i.reviewed() : i.added();
        boolean due = !CLOSED.contains(i.status()) && olderThan(last, today, REVIEW_AFTER_DAYS);
        return new View(i.name(), i.category(), i.status(), i.priority(), i.budget(), i.actual(), i.targetDate(),
                i.why(), i.concerns(), i.note(), last, due);
    }

    static boolean olderThan(String isoDate, LocalDate today, int days) {
        if (isoDate == null || isoDate.isBlank()) {
            return true; // never reviewed and no added date: worth a look
        }
        try {
            return ChronoUnit.DAYS.between(LocalDate.parse(isoDate), today) >= days;
        } catch (DateTimeParseException e) {
            return true;
        }
    }

    private static int priorityRank(String p) {
        int i = PRIORITY_ORDER.indexOf(p);
        return i < 0 ? PRIORITY_ORDER.size() : i;
    }

    private static String blankLast(String s) {
        return s == null || s.isBlank() ? "~" : s; // "~" sorts after digits
    }
}
