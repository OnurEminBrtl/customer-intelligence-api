package com.novashop.customerintelligence.campaign.service;
import com.novashop.customerintelligence.campaign.domain.*;
import com.novashop.customerintelligence.campaign.dto.*;
import com.novashop.customerintelligence.campaign.repository.*;
import com.novashop.customerintelligence.customer.service.InvalidPaginationException;
import com.novashop.customerintelligence.report.service.RfmWindow;
import com.novashop.customerintelligence.segmentation.dto.SegmentSummaryResponse;
import com.novashop.customerintelligence.segmentation.service.SegmentationService;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Service @Transactional(readOnly=true)
public class CampaignService {
    private final CampaignRepository campaigns;
    private final CampaignResultRepository results;
    private final SegmentationService segmentation;
    public CampaignService(CampaignRepository campaigns,CampaignResultRepository results,SegmentationService segmentation) {
        this.campaigns=campaigns; this.results=results; this.segmentation=segmentation;
    }
    @Transactional public CampaignResponse create(CampaignRequest r) {
        validateWindow(r);
        if(r.version()!=0) throw CampaignException.invalid("New campaigns require version 0.");
        return CampaignResponse.from(campaigns.saveAndFlush(new Campaign(r)));
    }
    public CampaignResponse get(UUID id) { return CampaignResponse.from(find(id)); }
    public CampaignPage list(int page,int size) {
        if(page<0 || size<1 || size>100) throw new InvalidPaginationException();
        var data=campaigns.findAll(PageRequest.of(page,size,Sort.by(Sort.Direction.DESC,"createdAt","id")));
        return new CampaignPage(data.stream().map(CampaignResponse::from).toList(),page,size,data.getTotalElements(),data.getTotalPages());
    }
    @Transactional public CampaignResponse update(UUID id,CampaignRequest r) {
        validateWindow(r); var c=find(id); c.edit(r); return CampaignResponse.from(campaigns.saveAndFlush(c));
    }
    public SegmentSummaryResponse audience(UUID id) { return audience(find(id)); }
    @Transactional public CampaignResponse transition(UUID id,CampaignStatus next,long version) {
        var c=find(id); c.requireVersion(version);
        Long count=next==CampaignStatus.ACTIVE && c.getStatus()!=CampaignStatus.ACTIVE ? audience(c).customerCount() : null;
        c.transition(next,version,count);
        return CampaignResponse.from(campaigns.saveAndFlush(c));
    }
    public ResultsResponse results(UUID id) {
        var c=find(id); return ResultsResponse.from(id,c.getVersion(),c.getCurrency(),results.findByCampaignIdOrderByVariant(id));
    }
    @Transactional public ResultsResponse recordResults(UUID id,ResultsRequest r) {
        var c=find(id); c.recordResults(r.version());
        if(r.a().exposed()+r.b().exposed()>c.getAudienceCountAtActivation())
            throw CampaignException.invalid("Combined arm exposure cannot exceed the recorded activation audience.");
        var existing=results.findByCampaignIdOrderByVariant(id);
        var rows=new ArrayList<CampaignResult>();
        for(var label:List.of("A","B")) {
            var row=existing.stream().filter(v->v.getVariant().equals(label)).findFirst().orElseGet(()->new CampaignResult(c,label));
            row.update(label.equals("A") ? r.a() : r.b()); rows.add(row);
        }
        campaigns.saveAndFlush(c); results.saveAllAndFlush(rows);
        return ResultsResponse.from(id,c.getVersion(),c.getCurrency(),rows);
    }
    private SegmentSummaryResponse audience(Campaign c) {
        return segmentation.summary(c.getReferenceDate(),c.getCurrency(),c.getLookbackDays(),c.getSegment());
    }
    private void validateWindow(CampaignRequest r) { RfmWindow.of(r.referenceDate(),r.currency(),r.lookbackDays()); }
    private Campaign find(UUID id) {
        return campaigns.findById(id).orElseThrow(()->new CampaignException(HttpStatus.NOT_FOUND,"CAMPAIGN_NOT_FOUND","Campaign not found."));
    }
}
