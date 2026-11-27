package com.somi.somi_api.data;

import java.math.BigDecimal;

/** Money parsing that matches the dashboards' fmt(): blank or non-numeric counts as 0. */
public final class Amounts {

    private Amounts() {
    }

    public static BigDecimal parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(raw.strip().replace(",", ""));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
