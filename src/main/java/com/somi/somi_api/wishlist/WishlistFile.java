package com.somi.somi_api.wishlist;

import java.math.BigDecimal;
import java.util.List;

import com.somi.somi_api.data.AppDocument;

/** SOMI-OS knowledge/finance/dashboard/wishlist-tracker/wishlist-tracker-data.json (item shape in SOMI-OS SCHEMA.md). */
public record WishlistFile(String app, List<Item> items) implements AppDocument {

    public record Item(String id, String name, String category, String horizon, String status, String priority,
            BigDecimal budget, String targetDate, List<String> why, List<String> concerns, String note,
            String added, String reviewed, BigDecimal actual) {
    }
}
