package com.novashop.customerintelligence.campaign.service;
import org.springframework.http.HttpStatus;
public class CampaignException extends RuntimeException {
    private final HttpStatus status;
    private final String code;
    public CampaignException(HttpStatus status, String code, String message) {
        super(message); this.status = status; this.code = code;
    }
    public HttpStatus status() { return status; }
    public String code() { return code; }
    public static CampaignException conflict(String message) {
        return new CampaignException(HttpStatus.CONFLICT, "INVALID_CAMPAIGN_CHANGE", message);
    }
    public static CampaignException invalid(String message) {
        return new CampaignException(HttpStatus.BAD_REQUEST, "INVALID_CAMPAIGN_REQUEST", message);
    }
}
