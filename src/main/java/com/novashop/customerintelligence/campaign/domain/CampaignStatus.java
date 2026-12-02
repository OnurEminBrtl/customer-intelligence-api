package com.novashop.customerintelligence.campaign.domain;
public enum CampaignStatus {
    DRAFT, ACTIVE, COMPLETED, CANCELLED;
    public boolean canTransitionTo(CampaignStatus next) {
        return this == next || (this == DRAFT && (next == ACTIVE || next == CANCELLED))
                || (this == ACTIVE && (next == COMPLETED || next == CANCELLED));
    }
}
