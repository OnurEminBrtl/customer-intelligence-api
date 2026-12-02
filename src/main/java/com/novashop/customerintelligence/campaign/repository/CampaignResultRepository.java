package com.novashop.customerintelligence.campaign.repository;
import com.novashop.customerintelligence.campaign.domain.CampaignResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CampaignResultRepository extends JpaRepository<CampaignResult,UUID> {
    List<CampaignResult> findByCampaignIdOrderByVariant(UUID campaignId);
}
