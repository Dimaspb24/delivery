package microarch.delivery.adapters.in.http;

import lombok.RequiredArgsConstructor;
import microarch.delivery.testclient.ApiClient;
import microarch.delivery.testclient.api.CompleteOrderApi;
import microarch.delivery.testclient.api.CreateCourierApi;
import microarch.delivery.testclient.api.CreateOrderApi;
import microarch.delivery.testclient.api.GetCouriersApi;
import microarch.delivery.testclient.api.GetOrdersApi;
import microarch.delivery.testclient.api.MoveCourierApi;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.servlet.context.ServletWebServerInitializedEvent;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;

@TestConfiguration(proxyBeanMethods = false)
@Import({ApiClient.class, CompleteOrderApi.class, CreateCourierApi.class, CreateOrderApi.class, GetCouriersApi.class,
        GetOrdersApi.class, MoveCourierApi.class})
@RequiredArgsConstructor
class DeliveryHttpTestClients {

    private final ApiClient client;

    @EventListener
    void configureBaseUrl(ServletWebServerInitializedEvent event) {
        client.setBasePath("http://localhost:" + event.getWebServer().getPort());
    }
}
