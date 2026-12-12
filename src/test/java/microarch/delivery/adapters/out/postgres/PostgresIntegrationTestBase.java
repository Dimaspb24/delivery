package microarch.delivery.adapters.out.postgres;

import microarch.delivery.DeliveryApplication;
import microarch.delivery.adapters.out.grpc.GeoStubConfiguration;
import microarch.delivery.core.ports.DomainEventProducer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        classes = {DeliveryApplication.class, PostgresIntegrationTestBase.PostgresConfiguration.class})
@TestPropertySource("classpath:delivery-integration.properties")
@MockitoBean(types = DomainEventProducer.class)
@Sql(statements = "TRUNCATE TABLE public.assignments, public.couriers, public.orders, public.outbox",
        config = @SqlConfig(transactionMode = SqlConfig.TransactionMode.ISOLATED))
public abstract class PostgresIntegrationTestBase {

    @TestConfiguration(proxyBeanMethods = false)
    @Import(GeoStubConfiguration.class)
    public static class PostgresConfiguration {

        @Bean
        @ServiceConnection
        PostgreSQLContainer<?> postgres() {
            return new PostgreSQLContainer<>("postgres:15.3");
        }
    }
}
