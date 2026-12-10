package com.somi.somi_api.data;

/**
 * Every SOMI-OS dashboard JSON carries a top-level "app" id (see SOMI-OS SCHEMA.md).
 * Records that map a whole file implement this so the reader can check the id.
 */
public interface AppDocument {
    String app();
}
