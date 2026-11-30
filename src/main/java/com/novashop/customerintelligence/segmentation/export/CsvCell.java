package com.novashop.customerintelligence.segmentation.export;

public final class CsvCell {
    private CsvCell() {
    }

    public static String encode(String value) {
        var text = value == null ? "" : value;
        var significant = text.stripLeading();
        // Defense in depth: exports currently contain typed identifiers/metrics, not customer text.
        if (!text.isEmpty() && (text.charAt(0) == '\t' || text.charAt(0) == '\r' || text.charAt(0) == '\n'
                || (!significant.isEmpty() && "=+-@＝＋－＠".indexOf(significant.charAt(0)) >= 0))) {
            text = "'" + text;
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
