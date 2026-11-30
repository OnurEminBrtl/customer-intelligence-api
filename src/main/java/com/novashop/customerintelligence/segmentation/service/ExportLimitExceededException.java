package com.novashop.customerintelligence.segmentation.service;

public class ExportLimitExceededException extends RuntimeException {
    public ExportLimitExceededException() {
        super("CSV export exceeds 10000 rows. Narrow the segment filter; no rows were exported.");
    }
}
