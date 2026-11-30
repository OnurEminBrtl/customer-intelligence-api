package com.novashop.customerintelligence.segmentation.export;

import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.report.service.RfmWindow;
import com.novashop.customerintelligence.segmentation.domain.Segment;
import com.novashop.customerintelligence.segmentation.dto.CustomerSegmentResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SegmentCsvTest {
    @Test
    void keepsNullScoresEmptyAndPreservesCentsAndReportContext() {
        var id = UUID.randomUUID();
        var window = RfmWindow.of(LocalDate.of(2026, 6, 30), CurrencyCode.PLN, 365);
        var row = new CustomerSegmentResponse(id, null, 0, new BigDecimal("0.00"), null, null, null, Segment.INACTIVE);
        var csv = new String(SegmentCsv.encode(window, "rfm-v1", List.of(row)), StandardCharsets.UTF_8);
        assertThat(csv).contains('"' + id.toString() + '"', "\"2026-06-30\",\"365\",\"PLN\",\"\",\"0\",\"0.00\",\"\",\"\",\"\",\"INACTIVE\",\"rfm-v1\"");
        assertThat(csv.split("\r\n")).hasSize(2);
    }
}
