package microarch.delivery.adapters.in.http;

import java.time.Duration;
import microarch.delivery.DeliveryApplication;
import microarch.delivery.adapters.out.postgres.PostgresIntegrationTestBase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        classes = {DeliveryApplication.class, PostgresIntegrationTestBase.PostgresConfiguration.class,
                DeliveryHttpTestClients.class})
@TestPropertySource(properties = "spring.jpa.hibernate.ddl-auto=create")
abstract class DeliveryHttpIntegrationTestBase extends PostgresIntegrationTestBase {

    protected static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(5);
}
