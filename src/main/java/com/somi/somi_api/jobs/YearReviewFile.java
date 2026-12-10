package com.somi.somi_api.jobs;

import java.util.List;

import com.somi.somi_api.data.AppDocument;

/** The applications[] part of SOMI-OS knowledge/admin/dashboard/year-review-YYYY/year-review-YYYY-data.json. */
public record YearReviewFile(String app, List<Application> applications) implements AppDocument {

    /** commuteTime is "HH:MM" one way; commuteCost is THB per month. */
    public record Application(String id, String company, String role, String applied, String status, String url,
            String note, String location, Double distanceKm, String commuteTime, Double commuteCost) {
    }
}
