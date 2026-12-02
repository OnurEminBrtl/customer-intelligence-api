package com.novashop.customerintelligence.campaign.domain;
import com.novashop.customerintelligence.campaign.dto.ResultsRequest;
import com.novashop.customerintelligence.campaign.service.CampaignException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;
@Entity @Table(name="campaign_results")
public class CampaignResult {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="campaign_id",nullable=false,updatable=false) private Campaign campaign;
    @Column(nullable=false,length=1,updatable=false) private String variant;
    @Column(nullable=false) private long exposed;
    @Column(nullable=false) private long conversions;
    @Column(nullable=false) private long newCustomers;
    @Column(nullable=false,precision=14,scale=2) private BigDecimal spend;
    @Column(nullable=false,precision=14,scale=2) private BigDecimal revenue;
    protected CampaignResult() { }
    public CampaignResult(Campaign campaign,String variant) { this.campaign=campaign; this.variant=variant; }
    public void update(ResultsRequest.Arm arm) {
        if (arm.conversions()>arm.exposed() || arm.newCustomers()>arm.conversions())
            throw CampaignException.invalid("Each arm requires newCustomers <= conversions <= exposed.");
        if (arm.exposed()==0 && (arm.revenue().signum()>0 || arm.spend().signum()>0))
            throw CampaignException.invalid("An empty arm must have zero spend and revenue.");
        if (arm.conversions()==0 && arm.revenue().signum()>0)
            throw CampaignException.invalid("Revenue requires at least one conversion.");
        exposed=arm.exposed(); conversions=arm.conversions(); newCustomers=arm.newCustomers();
        spend=arm.spend(); revenue=arm.revenue();
    }
    public String getVariant(){return variant;} public long getExposed(){return exposed;}
    public long getConversions(){return conversions;} public long getNewCustomers(){return newCustomers;}
    public BigDecimal getSpend(){return spend;} public BigDecimal getRevenue(){return revenue;}
}
