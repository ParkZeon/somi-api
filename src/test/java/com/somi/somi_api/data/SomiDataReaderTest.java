package com.somi.somi_api.data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SomiDataReaderTest {

    record Doc(String app, String title) implements AppDocument {
    }

    @TempDir
    Path root;

    private void write(String rel, String json) throws Exception {
        Path f = root.resolve(rel);
        Files.createDirectories(f.getParent());
        Files.writeString(f, json);
    }

    @Test
    void readsMatchingFileAndIgnoresUnknownFields() throws Exception {
        write("knowledge/x/data.json", "{\"app\":\"somi-x\",\"title\":\"hi\",\"extra\":[1,2]}");

        Doc doc = new SomiDataReader(root).read("knowledge/x/data.json", "somi-x", Doc.class);

        assertThat(doc.title()).isEqualTo("hi");
    }

    @Test
    void wrongAppIdIsRejected() throws Exception {
        write("knowledge/x/data.json", "{\"app\":\"somi-fitness-dashboard\",\"title\":\"hi\"}");

        assertThatThrownBy(() -> new SomiDataReader(root).read("knowledge/x/data.json", "somi-x", Doc.class))
                .isInstanceOf(SomiDataException.class)
                .hasMessageContaining("expected app id \"somi-x\"")
                .hasMessageContaining("somi-fitness-dashboard");
    }

    @Test
    void missingFileIsReported() {
        assertThatThrownBy(() -> new SomiDataReader(root).read("knowledge/none.json", "somi-x", Doc.class))
                .isInstanceOf(SomiDataException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void brokenJsonIsReported() throws Exception {
        write("knowledge/x/data.json", "{\"app\":");

        assertThatThrownBy(() -> new SomiDataReader(root).read("knowledge/x/data.json", "somi-x", Doc.class))
                .isInstanceOf(SomiDataException.class)
                .hasMessageContaining("Invalid JSON");
    }

    @Test
    void pathOutsideRootIsRejected() {
        assertThatThrownBy(() -> new SomiDataReader(root).read("../secret.json", "somi-x", Doc.class))
                .isInstanceOf(SomiDataException.class)
                .hasMessageContaining("escapes");
    }

    @Test
    void amountsMatchDashboardParsing() {
        assertThat(Amounts.parse("1,250.50")).isEqualByComparingTo("1250.50");
        assertThat(Amounts.parse("")).isEqualByComparingTo("0");
        assertThat(Amounts.parse("abc")).isEqualByComparingTo("0");
        assertThat(Amounts.parse(null)).isEqualByComparingTo("0");
    }
}
