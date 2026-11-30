package com.novashop.customerintelligence.report.service;

public class InvalidRfmRequestException extends RuntimeException {
    public InvalidRfmRequestException() {
        super("A reference date no later than today (UTC), a currency and a 1-3660 day window are required. "
                + "The observation window must stay within year 0001 or later.");
    }
}
