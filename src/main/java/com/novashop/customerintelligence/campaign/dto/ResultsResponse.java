package com.novashop.customerintelligence.campaign.dto;
import com.novashop.customerintelligence.campaign.domain.CampaignResult;
import com.novashop.customerintelligence.order.domain.CurrencyCode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
public record ResultsResponse(UUID campaignId,long campaignVersion,CurrencyCode currency,String source,
        List<Arm> variants,BigDecimal conversionRateDifferencePercentagePoints) {
    public record Arm(String variant,long exposed,long conversions,long newCustomers,BigDecimal spend,
            BigDecimal revenue,BigDecimal conversionRatePercent,BigDecimal cac,BigDecimal roas) {
        public static Arm from(CampaignResult r) {
            return new Arm(r.getVariant(),r.getExposed(),r.getConversions(),r.getNewCustomers(),r.getSpend(),r.getRevenue(),
                    rate(r.getConversions(),r.getExposed()),divide(r.getSpend(),BigDecimal.valueOf(r.getNewCustomers()),2),
                    divide(r.getRevenue(),r.getSpend(),4));
        }
    }
    public static BigDecimal rate(long numerator,long denominator) {
        return divide(BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(100)),BigDecimal.valueOf(denominator),4);
    }
    private static BigDecimal divide(BigDecimal n,BigDecimal d,int scale) {
        return d.signum()==0 ? null : n.divide(d,scale,RoundingMode.HALF_UP);
    }
    public static ResultsResponse from(UUID id,long version,CurrencyCode currency,List<CampaignResult> rows) {
        var arms=rows.stream().map(Arm::from).toList();
        var a=rows.stream().filter(r->r.getVariant().equals("A")).findFirst();
        var b=rows.stream().filter(r->r.getVariant().equals("B")).findFirst();
        BigDecimal difference=null;
        if(a.isPresent() && b.isPresent() && a.get().getExposed()>0 && b.get().getExposed()>0) {
            difference=rate(b.get().getConversions(),b.get().getExposed()).subtract(rate(a.get().getConversions(),a.get().getExposed()));
        }
        return new ResultsResponse(id,version,currency,"MANUAL_UNVERIFIED",arms,difference);
    }
}
