package com.courierdesk.shipment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class CsvTest {
    @Test
    void readsQuotedCommasAndBlankLines() {
        assertThat(Csv.parse("a,b\r\n\n1,\"x, \"\"y\"\"\"\n"))
                .containsExactly(List.of("a", "b"), List.of("1", "x, \"y\""));
    }

    @Test
    void neutralisesFormulas() {
        assertThat(Csv.line(List.of("=1+1"))).isEqualTo("\"'=1+1\"\n");
    }
}
