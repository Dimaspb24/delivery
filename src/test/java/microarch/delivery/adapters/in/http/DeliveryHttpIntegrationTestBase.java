package microarch.delivery.adapters.in.http;

import microarch.delivery.DeliveryApplication;
import microarch.delivery.adapters.out.postgres.PostgresIntegrationTestBase;
import microarch.delivery.testclient.ApiClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        classes = {DeliveryApplication.class, PostgresIntegrationTestBase.PostgresConfiguration.class})
@TestPropertySource(properties = "spring.jpa.hibernate.ddl-auto=create")
abstract class DeliveryHttpIntegrationTestBase extends PostgresIntegrationTestBase {

    @LocalServerPort
    private int port;

    protected ApiClient apiClient() {
        return new ApiClient().setBasePath("http://localhost:" + port);
    }
}
