package com.novashop.customerintelligence.campaign;
import com.novashop.customerintelligence.PostgresIntegrationTest;
import com.novashop.customerintelligence.campaign.dto.*;
import com.novashop.customerintelligence.campaign.domain.*;
import com.novashop.customerintelligence.campaign.repository.CampaignRepository;
import com.novashop.customerintelligence.order.domain.CurrencyCode;
import com.novashop.customerintelligence.segmentation.domain.Segment;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
class CampaignApiIT extends PostgresIntegrationTest {
    @Autowired TestRestTemplate http;
    @Autowired JdbcTemplate jdbc;
    @Autowired CampaignRepository campaigns;
    @Autowired PlatformTransactionManager tx;
    static final String BASE="/api/v1/campaigns";
    @BeforeEach void fixture() {
        jdbc.update("DELETE FROM campaign_results"); jdbc.update("DELETE FROM campaigns");
        jdbc.update("DELETE FROM orders"); jdbc.update("DELETE FROM customers");
        for(int i=0;i<4;i++) jdbc.update("INSERT INTO customers(id,first_name,last_name,email) VALUES (?,?,?,?)",UUID.randomUUID(),"Demo","Customer",i+"@example.test");
    }
    CampaignRequest request(long version) {
        var d=LocalDate.of(2026,6,30);
        return new CampaignRequest("Win back","Measure return purchases",Segment.INACTIVE,CampaignChannel.EMAIL,
                new BigDecimal("100.00"),CurrencyCode.PLN,d,d.plusDays(7),d,365,version);
    }
    CampaignResponse create() {
        var response=http.postForEntity(BASE,request(0),CampaignResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().getLocation().getPath()).isEqualTo(BASE+"/"+response.getBody().id());
        return response.getBody();
    }
    CampaignResponse transition(CampaignResponse c,CampaignStatus status) {
        return http.exchange(BASE+"/"+c.id()+"/status",HttpMethod.PUT,
                new HttpEntity<>(Map.of("status",status,"version",c.version())),CampaignResponse.class).getBody();
    }
    ResultsRequest results(long version) {
        return new ResultsRequest(version,new ResultsRequest.Arm(2,1,1,new BigDecimal("5.00"),new BigDecimal("20.00")),
                new ResultsRequest.Arm(2,1,0,BigDecimal.ZERO,new BigDecimal("10.00")));
    }
    @Test void persistedLifecycleAudienceAndResults() {
        var c=create();
        assertThat(c.status()).isEqualTo(CampaignStatus.DRAFT);
        assertThat(http.getForObject(BASE,CampaignPage.class).totalElements()).isEqualTo(1);
        var audience=http.getForObject(BASE+"/"+c.id()+"/audience",Map.class);
        assertThat(audience.get("customerCount")).isEqualTo(4);
        var active=transition(c,CampaignStatus.ACTIVE);
        assertThat(active.version()).isGreaterThan(c.version()); assertThat(active.audienceCountAtActivation()).isEqualTo(4);
        jdbc.update("INSERT INTO customers(id,first_name,last_name,email) VALUES (?,?,?,?)",UUID.randomUUID(),"Later","Demo","later@example.test");
        assertThat(http.getForObject(BASE+"/"+c.id(),CampaignResponse.class).audienceCountAtActivation()).isEqualTo(4);
        var completed=transition(active,CampaignStatus.COMPLETED);
        var response=http.exchange(BASE+"/"+c.id()+"/results",HttpMethod.PUT,new HttpEntity<>(results(completed.version())),ResultsResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().variants()).hasSize(2);
        assertThat(response.getBody().variants().getFirst().roas()).isEqualByComparingTo("4");
        assertThat(response.getBody().conversionRateDifferencePercentagePoints()).isEqualByComparingTo("0");
        assertThat(http.exchange(BASE+"/"+c.id()+"/results",HttpMethod.PUT,new HttpEntity<>(results(completed.version())),ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        var fetched=http.getForObject(BASE+"/"+c.id()+"/results",ResultsResponse.class);
        assertThat(fetched.campaignVersion()).isGreaterThan(completed.version());
        assertThat(fetched.source()).isEqualTo("MANUAL_UNVERIFIED");
    }
    @Test void rejectsInvalidRequestsAndFrozenEdits() {
        var c=create();
        assertThat(http.exchange(BASE+"/"+c.id()+"/results",HttpMethod.PUT,new HttpEntity<>(results(c.version())),ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        var updated=http.exchange(BASE+"/"+c.id(),HttpMethod.PUT,new HttpEntity<>(request(c.version())),CampaignResponse.class).getBody();
        // Unchanged requests may keep the same version; changing state must advance it.
        var active=transition(updated,CampaignStatus.ACTIVE);
        assertThat(http.exchange(BASE+"/"+c.id(),HttpMethod.PUT,new HttpEntity<>(request(active.version())),ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(http.exchange(BASE+"/"+c.id()+"/status",HttpMethod.PUT,new HttpEntity<>(Map.of("status","CANCELLED","version",c.version())),ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(http.getForEntity(BASE+"?size=101",ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(http.getForEntity(BASE+"/"+UUID.randomUUID(),ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
    @Test void rejectsEmptyAudienceAndImpossibleAggregateResults() {
        var c=create(); jdbc.update("DELETE FROM customers");
        assertThat(http.exchange(BASE+"/"+c.id()+"/status",HttpMethod.PUT,new HttpEntity<>(Map.of("status","ACTIVE","version",0)),ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        jdbc.update("INSERT INTO customers(id,first_name,last_name,email) VALUES (?,?,?,?)",UUID.randomUUID(),"Single","Demo","single@example.test");
        var completed=transition(transition(c,CampaignStatus.ACTIVE),CampaignStatus.COMPLETED);
        assertThat(http.exchange(BASE+"/"+c.id()+"/results",HttpMethod.PUT,new HttpEntity<>(results(completed.version())),ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM campaign_results",Long.class)).isZero();
        assertThat(http.getForObject(BASE+"/"+c.id(),CampaignResponse.class).version()).isEqualTo(completed.version());
    }
    @Test void databaseConstraintsAndOptimisticLockingAreReal() {
        var c=create(); var transaction=new TransactionTemplate(tx);
        var stale=transaction.execute(s->campaigns.findById(c.id()).orElseThrow());
        transition(c,CampaignStatus.CANCELLED);
        stale.transition(CampaignStatus.ACTIVE,0,4L);
        assertThatThrownBy(()->transaction.execute(s->campaigns.saveAndFlush(stale))).isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThatThrownBy(()->jdbc.update("UPDATE campaigns SET budget=-1 WHERE id=?",c.id())).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(()->jdbc.update("UPDATE campaigns SET status='COMPLETED' WHERE id=?",c.id())).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM flyway_schema_history WHERE version='3' AND success",Integer.class)).isEqualTo(1);
    }
    @Test void rejectsMalformedTypedResultsWithoutChangingTheCampaign() {
        var c=transition(transition(create(),CampaignStatus.ACTIVE),CampaignStatus.COMPLETED);
        var headers=new HttpHeaders(); headers.setContentType(MediaType.APPLICATION_JSON);
        for(var arm:List.of(
                "{\"exposed\":1.5,\"conversions\":0,\"newCustomers\":0,\"spend\":0,\"revenue\":0}",
                "{\"exposed\":null,\"conversions\":0,\"newCustomers\":0,\"spend\":0,\"revenue\":0}",
                "{\"conversions\":0,\"newCustomers\":0,\"spend\":0,\"revenue\":0}",
                "{\"exposed\":0,\"conversions\":0,\"newCustomers\":0,\"spend\":-1,\"revenue\":0}",
                "{\"exposed\":0,\"conversions\":0,\"newCustomers\":0,\"spend\":0.001,\"revenue\":0}")) {
            var body="{\"version\":"+c.version()+",\"a\":"+arm+",\"b\":{\"exposed\":0,\"conversions\":0,\"newCustomers\":0,\"spend\":0,\"revenue\":0}}";
            assertThat(http.exchange(BASE+"/"+c.id()+"/results",HttpMethod.PUT,new HttpEntity<>(body,headers),ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM campaign_results",Long.class)).isZero();
        assertThat(http.getForObject(BASE+"/"+c.id(),CampaignResponse.class).version()).isEqualTo(c.version());
    }
    @Test void validatesDatesWindowMoneyAndCreateVersion() {
        var d=LocalDate.of(2026,6,30);
        for(var request:List.of(
                new CampaignRequest("Test","Goal",Segment.VIP,CampaignChannel.EMAIL,new BigDecimal("-0.01"),CurrencyCode.PLN,d,d,d,30,0L),
                new CampaignRequest("Test","Goal",Segment.VIP,CampaignChannel.EMAIL,new BigDecimal("0.001"),CurrencyCode.PLN,d,d,d,30,0L),
                new CampaignRequest("Test","Goal",Segment.VIP,CampaignChannel.EMAIL,BigDecimal.ZERO,CurrencyCode.PLN,d,d.minusDays(1),d,30,0L),
                new CampaignRequest("Test","Goal",Segment.VIP,CampaignChannel.EMAIL,BigDecimal.ZERO,CurrencyCode.PLN,d,d,d,0,0L),
                new CampaignRequest("Test","Goal",Segment.VIP,CampaignChannel.EMAIL,BigDecimal.ZERO,CurrencyCode.PLN,d,d,LocalDate.now().plusDays(2),30,0L),
                request(1)))
            assertThat(http.postForEntity(BASE,request,ProblemDetail.class).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        var c=create();
        var cancelled=transition(c,CampaignStatus.CANCELLED);
        assertThat(transition(cancelled,CampaignStatus.CANCELLED)).isEqualTo(cancelled);
        assertThat(http.getForObject(BASE+"/"+c.id()+"/results",ResultsResponse.class).variants()).isEmpty();
    }

}
