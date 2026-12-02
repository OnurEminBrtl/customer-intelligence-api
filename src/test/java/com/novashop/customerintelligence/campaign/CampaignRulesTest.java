package com.novashop.customerintelligence.campaign;
import com.novashop.customerintelligence.campaign.domain.*;
import com.novashop.customerintelligence.campaign.dto.*;
import com.novashop.customerintelligence.campaign.service.CampaignException;
import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.segmentation.domain.Segment;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
class CampaignRulesTest {
    private Campaign draft() {
        var date=LocalDate.of(2026,6,30);
        return new Campaign(new CampaignRequest("Win back","Test repeat purchase",Segment.AT_RISK,CampaignChannel.EMAIL,
                new BigDecimal("100.00"),CurrencyCode.PLN,date,date,date,365,0L));
    }
    @Test void lifecycleFreezesDraftAndRejectsTerminalTransitions() {
        var c=draft();
        assertThatThrownBy(()->c.transition(CampaignStatus.COMPLETED,0,null)).isInstanceOf(CampaignException.class);
        assertThatThrownBy(()->c.transition(CampaignStatus.ACTIVE,0,0L)).isInstanceOf(CampaignException.class);
        c.transition(CampaignStatus.ACTIVE,0,10L);
        c.transition(CampaignStatus.ACTIVE,0,null);
        assertThat(c.getAudienceCountAtActivation()).isEqualTo(10);
        assertThatThrownBy(()->c.edit(new CampaignRequest("Changed","Test",Segment.VIP,CampaignChannel.SMS,
                BigDecimal.ZERO,CurrencyCode.EUR,LocalDate.now(),LocalDate.now(),LocalDate.now(),30,0L)))
                .isInstanceOf(CampaignException.class);
        c.transition(CampaignStatus.COMPLETED,0,null);
        assertThatThrownBy(()->c.transition(CampaignStatus.ACTIVE,0,10L)).isInstanceOf(CampaignException.class);
        assertThatThrownBy(()->c.recordResults(1)).isInstanceOf(CampaignException.class);
    }
    @Test void cancellationDoesNotRequireAnAudience() {
        var c=draft(); c.transition(CampaignStatus.CANCELLED,0,null);
        assertThat(c.getActivatedAt()).isNull();
        assertThatThrownBy(()->c.recordResults(0)).isInstanceOf(CampaignException.class);
    }
    @Test void calculatesExactKpisAndHandlesZeroDenominators() {
        var c=draft();
        var a=new CampaignResult(c,"A");
        a.update(new ResultsRequest.Arm(100,10,4,new BigDecimal("20.00"),new BigDecimal("60.00")));
        var b=new CampaignResult(c,"B");
        b.update(new ResultsRequest.Arm(100,12,0,BigDecimal.ZERO,new BigDecimal("72.00")));
        var data=ResultsResponse.from(UUID.randomUUID(),0,CurrencyCode.PLN,List.of(a,b));
        assertThat(data.variants().getFirst().conversionRatePercent()).isEqualByComparingTo("10");
        assertThat(data.variants().getFirst().cac()).isEqualByComparingTo("5.00");
        assertThat(data.variants().getFirst().roas()).isEqualByComparingTo("3.0000");
        assertThat(data.variants().get(1).cac()).isNull(); assertThat(data.variants().get(1).roas()).isNull();
        assertThat(data.conversionRateDifferencePercentagePoints()).isEqualByComparingTo("2");
        assertThat(ResultsResponse.rate(0,0)).isNull();
        assertThat(ResultsResponse.rate(1,3)).isEqualByComparingTo("33.3333");
    }
    @Test void rejectsImpossibleCountsAndUnattributedRevenue() {
        var a=new CampaignResult(draft(),"A");
        for(var arm:List.of(new ResultsRequest.Arm(1,2,0,BigDecimal.ZERO,BigDecimal.ZERO),
                new ResultsRequest.Arm(1,1,2,BigDecimal.ZERO,BigDecimal.ZERO),
                new ResultsRequest.Arm(0,0,0,BigDecimal.ONE,BigDecimal.ZERO),
                new ResultsRequest.Arm(1,0,0,BigDecimal.ZERO,BigDecimal.ONE)))
            assertThatThrownBy(()->a.update(arm)).isInstanceOf(CampaignException.class);
    }
}
