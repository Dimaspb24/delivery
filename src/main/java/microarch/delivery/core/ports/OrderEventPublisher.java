package microarch.delivery.core.ports;

public interface OrderEventPublisher {

    void publish(OrderIntegrationEvent event);
}
