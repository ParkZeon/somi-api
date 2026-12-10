package com.somi.somi_api.budget;

import java.util.List;

import com.somi.somi_api.data.AppDocument;

/**
 * The parts of SOMI-OS knowledge/finance/dashboard/finance-tracker/finance-tracker-data.json the tools read.
 * Amounts are strings in the file (the dashboard stores what was typed).
 */
public record BudgetFile(String app, List<Month> months, Integer dailyCap) implements AppDocument {

    /** One month, label "YYYY-MM". */
    public record Month(String label, List<Entry> income, List<Entry> expenses, List<Entry> fixed, List<Entry> debt) {
    }

    /** A row in any list. {@code done} is only used by fixed costs and debt. */
    public record Entry(String name, String amount, String currency, String wallet, String date, Boolean done) {
    }
}
