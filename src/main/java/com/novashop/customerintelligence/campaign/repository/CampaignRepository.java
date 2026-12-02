package com.novashop.customerintelligence.campaign.repository;
import com.novashop.customerintelligence.campaign.domain.Campaign;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface CampaignRepository extends JpaRepository<Campaign,UUID> { }
