package com.somi.somi_api.data;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads a dashboard JSON file from SOMI-OS into a record and checks its "app" id.
 * Read-only: nothing here writes to SOMI-OS.
 */
@Component
public class SomiDataReader {

    // The dashboards add fields over time; records only declare what the tools use.
    private final JsonMapper mapper = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private final Path somiRoot;

    public SomiDataReader(@Value("${somi.root}") Path somiRoot) {
        this.somiRoot = somiRoot.normalize();
    }

    /**
     * @param relativePath path under the SOMI-OS root, e.g. "knowledge/finance/dashboard/wishlist-tracker/wishlist-tracker-data.json"
     * @param expectedApp  the file's required "app" id, e.g. "somi-wishlist"
     */
    public <T extends AppDocument> T read(String relativePath, String expectedApp, Class<T> type) {
        Path file = somiRoot.resolve(relativePath).normalize();
        if (!file.startsWith(somiRoot)) {
            throw new SomiDataException("Path escapes the SOMI-OS root: " + relativePath);
        }
        if (!Files.isRegularFile(file)) {
            throw new SomiDataException("Data file not found: " + relativePath);
        }
        T doc;
        try {
            doc = mapper.readValue(Files.readString(file, StandardCharsets.UTF_8), type);
        } catch (JacksonException e) {
            throw new SomiDataException("Invalid JSON in " + relativePath + ": " + e.getOriginalMessage(), e);
        } catch (IOException e) {
            throw new SomiDataException("Could not read " + relativePath + ": " + e.getMessage(), e);
        }
        if (doc == null || !expectedApp.equals(doc.app())) {
            throw new SomiDataException("Wrong file at " + relativePath + ": expected app id \"" + expectedApp
                    + "\" but found \"" + (doc == null ? null : doc.app()) + "\"");
        }
        return doc;
    }
}
