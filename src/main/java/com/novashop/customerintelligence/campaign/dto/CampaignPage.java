package com.novashop.customerintelligence.campaign.dto;
import java.util.List;
public record CampaignPage(List<CampaignResponse> content,int page,int size,long totalElements,int totalPages) { }
