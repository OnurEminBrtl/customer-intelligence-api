package com.novashop.customerintelligence.campaign.domain;
import com.novashop.customerintelligence.campaign.dto.CampaignRequest;
import com.novashop.customerintelligence.campaign.service.CampaignException;
import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.segmentation.domain.Segment;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
@Entity @Table(name="campaigns")
public class Campaign {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(nullable=false,length=120) private String name;
    @Column(nullable=false,length=1000) private String objective;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private Segment segment;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private CampaignChannel channel;
    @Column(nullable=false,precision=14,scale=2) private BigDecimal budget;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=3) private CurrencyCode currency;
    @Column(nullable=false) private LocalDate startDate;
    @Column(nullable=false) private LocalDate endDate;
    @Column(nullable=false) private LocalDate referenceDate;
    @Column(nullable=false) private int lookbackDays;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private CampaignStatus status=CampaignStatus.DRAFT;
    private Long audienceCountAtActivation;
    private Instant activatedAt;
    @Column(nullable=false,updatable=false) private Instant createdAt;
    @Column(nullable=false) private Instant updatedAt;
    @Version private long version;
    protected Campaign() { }
    public Campaign(CampaignRequest request) { edit(request); }
    public void requireVersion(long expected) {
        if (expected != version) throw CampaignException.conflict("This campaign changed. Reload it before editing.");
    }
    public void edit(CampaignRequest r) {
        requireVersion(r.version());
        if (status != CampaignStatus.DRAFT) throw CampaignException.conflict("Only draft campaigns can be edited.");
        if (r.startDate().isAfter(r.endDate())) throw CampaignException.invalid("End date must be on or after start date.");
        if (r.startDate().getYear()<1 || r.endDate().getYear()>9999) throw CampaignException.invalid("Dates must be within years 1-9999.");
        name=r.name(); objective=r.objective(); segment=r.segment(); channel=r.channel();
        budget=r.budget().setScale(2,RoundingMode.UNNECESSARY); currency=r.currency();
        startDate=r.startDate(); endDate=r.endDate(); referenceDate=r.referenceDate(); lookbackDays=r.lookbackDays();
    }
    public void transition(CampaignStatus next, long expected, Long audience) {
        requireVersion(expected);
        if (!status.canTransitionTo(next)) throw CampaignException.conflict("This campaign status transition is not allowed.");
        if (status == next) return;
        if (next == CampaignStatus.ACTIVE) {
            if (audience == null || audience <= 0) throw CampaignException.conflict("A non-empty audience is required to activate a campaign.");
            audienceCountAtActivation=audience; activatedAt=Instant.now().truncatedTo(ChronoUnit.MICROS);
        }
        status=next;
    }
    public void recordResults(long expected) {
        requireVersion(expected);
        if (status != CampaignStatus.COMPLETED) throw CampaignException.conflict("Complete the campaign before recording results.");
        updatedAt=Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
    @PrePersist void initialize() { createdAt=Instant.now().truncatedTo(ChronoUnit.MICROS); updatedAt=createdAt; }
    @PreUpdate void touch() { updatedAt=Instant.now().truncatedTo(ChronoUnit.MICROS); }
    public UUID getId(){return id;} public String getName(){return name;} public String getObjective(){return objective;}
    public Segment getSegment(){return segment;} public CampaignChannel getChannel(){return channel;}
    public BigDecimal getBudget(){return budget;} public CurrencyCode getCurrency(){return currency;}
    public LocalDate getStartDate(){return startDate;} public LocalDate getEndDate(){return endDate;}
    public LocalDate getReferenceDate(){return referenceDate;} public int getLookbackDays(){return lookbackDays;}
    public CampaignStatus getStatus(){return status;} public Long getAudienceCountAtActivation(){return audienceCountAtActivation;}
    public Instant getActivatedAt(){return activatedAt;} public Instant getCreatedAt(){return createdAt;}
    public Instant getUpdatedAt(){return updatedAt;} public long getVersion(){return version;}
}
