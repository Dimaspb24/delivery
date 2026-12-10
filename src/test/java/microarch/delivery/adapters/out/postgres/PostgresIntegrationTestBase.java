package microarch.delivery.adapters.out.postgres;

import microarch.delivery.DeliveryApplication;
import microarch.delivery.adapters.out.grpc.GeoStubConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        classes = {DeliveryApplication.class, PostgresIntegrationTestBase.PostgresConfiguration.class})
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "spring.jpa.open-in-view=false",
        "spring.quartz.auto-startup=false",
        "spring.kafka.listener.auto-startup=false"
})
@Sql(statements = "TRUNCATE TABLE public.assignments, public.couriers, public.orders",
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
