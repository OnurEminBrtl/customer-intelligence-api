package com.novashop.customerintelligence;

import com.novashop.customerintelligence.customer.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import com.novashop.customerintelligence.segmentation.repository.SegmentationRepository;
import com.novashop.customerintelligence.report.repository.RfmRepository;
import com.novashop.customerintelligence.order.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration"
})
class CustomerIntelligenceApplicationTests {
    @MockitoBean
    private CustomerRepository repository;

    @MockitoBean
    private OrderRepository orderRepository;

    @MockitoBean
    private RfmRepository rfmRepository;

    @MockitoBean
    private SegmentationRepository segmentationRepository;

    @MockitoBean
    private com.novashop.customerintelligence.campaign.repository.CampaignRepository campaignRepository;
    @MockitoBean
    private com.novashop.customerintelligence.campaign.repository.CampaignResultRepository campaignResultRepository;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void startsHttpServerWithPersistenceReplacedForBootstrapCheck() {
        var response = restTemplate.getForEntity("/", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
