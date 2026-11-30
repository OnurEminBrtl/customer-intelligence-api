package com.novashop.customerintelligence.report.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CustomerRfmResponse(UUID customerId, Integer recencyDays, long frequency, BigDecimal monetary) {
}
