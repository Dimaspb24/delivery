package microarch.delivery.core.application.eventhandlers;

import lombok.RequiredArgsConstructor;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;
import microarch.delivery.core.ports.OrderEventPublisher;
import microarch.delivery.core.ports.OrderIntegrationEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class OrderDomainEventHandler {

    private final OrderEventPublisher publisher;

    @TransactionalEventListener
    public void onAssigned(OrderAssignedDomainEvent event) {
        publisher.publish(new OrderIntegrationEvent(event.getOrderId(), OrderIntegrationEvent.Type.ASSIGNED));
    }

    @TransactionalEventListener
    public void onCompleted(OrderCompletedDomainEvent event) {
        publisher.publish(new OrderIntegrationEvent(event.getOrderId(), OrderIntegrationEvent.Type.COMPLETED));
    }
}
