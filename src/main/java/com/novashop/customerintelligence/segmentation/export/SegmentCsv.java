package com.novashop.customerintelligence.segmentation.export;

import com.novashop.customerintelligence.report.service.RfmWindow;
import com.novashop.customerintelligence.segmentation.dto.CustomerSegmentResponse;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public final class SegmentCsv {
    private SegmentCsv() {
    }

    public static byte[] encode(RfmWindow window, String policyVersion, List<CustomerSegmentResponse> rows) {
        var csv = new StringBuilder();
        append(csv, "customer_id", "reference_date", "lookback_days", "currency", "recency_days", "frequency",
                "monetary", "r_score", "f_score", "m_score", "segment", "policy_version");
        for (var row : rows) {
            append(csv, row.customerId().toString(), window.referenceDate().toString(),
                    Integer.toString(window.lookbackDays()), window.currency().name(), value(row.recencyDays()),
                    Long.toString(row.frequency()), row.monetary().toPlainString(), value(row.rScore()),
                    value(row.fScore()), value(row.mScore()), row.segment().name(), policyVersion);
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String value(Integer value) {
        return value == null ? null : value.toString();
    }

    private static void append(StringBuilder csv, String... cells) {
        csv.append(Arrays.stream(cells).map(CsvCell::encode).collect(Collectors.joining(","))).append("\r\n");
    }
}
