package com.novashop.customerintelligence.campaign.controller;
import com.novashop.customerintelligence.campaign.domain.CampaignStatus;
import com.novashop.customerintelligence.campaign.dto.*;
import com.novashop.customerintelligence.campaign.service.CampaignService;
import com.novashop.customerintelligence.segmentation.dto.SegmentSummaryResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import java.util.UUID;
@RestController @RequestMapping("/api/v1/campaigns")
public class CampaignController {
    private final CampaignService service;
    public CampaignController(CampaignService service) { this.service=service; }
    @PostMapping public ResponseEntity<CampaignResponse> create(@Valid @RequestBody CampaignRequest request) {
        var c=service.create(request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(c.id()).toUri()).body(c);
    }
    @GetMapping public CampaignPage list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) { return service.list(page,size); }
    @GetMapping("/{id}") public CampaignResponse get(@PathVariable UUID id) { return service.get(id); }
    @PutMapping("/{id}") public CampaignResponse update(@PathVariable UUID id,@Valid @RequestBody CampaignRequest request) { return service.update(id,request); }
    @GetMapping("/{id}/audience") public SegmentSummaryResponse audience(@PathVariable UUID id) { return service.audience(id); }
    public record StatusRequest(@NotNull CampaignStatus status,@NotNull @Min(0) Long version) { }
    @PutMapping("/{id}/status") public CampaignResponse status(@PathVariable UUID id,@Valid @RequestBody StatusRequest request) { return service.transition(id,request.status(),request.version()); }
    @GetMapping("/{id}/results") public ResultsResponse results(@PathVariable UUID id) { return service.results(id); }
    @PutMapping("/{id}/results") public ResultsResponse results(@PathVariable UUID id,@Valid @RequestBody ResultsRequest request) { return service.recordResults(id,request); }
}
