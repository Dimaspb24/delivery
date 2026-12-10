package microarch.delivery.adapters.out.kafka;

import com.google.protobuf.Message;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import libs.ddd.DomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;
import microarch.delivery.core.ports.DomainEventProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import queues.order.events.OrderEventsProto.OrderAssignedIntegrationEvent;
import queues.order.events.OrderEventsProto.OrderCompletedIntegrationEvent;

@Component
public class KafkaDomainEventProducer implements DomainEventProducer {

    private final KafkaTemplate<String, byte[]> kafka;
    private final String topic;

    public KafkaDomainEventProducer(KafkaTemplate<String, byte[]> kafka,
            @Value("${app.kafka.order-events-topic}") String topic) {
        this.kafka = kafka;
        this.topic = topic;
    }

    @Override
    public void produce(DomainEvent event) {
        switch (event) {
            case OrderAssignedDomainEvent assigned -> send(event.getEventId(), assigned.getOrderId(),
                    OrderAssignedIntegrationEvent.newBuilder().setOrderId(assigned.getOrderId().toString()).build());
            case OrderCompletedDomainEvent completed -> send(event.getEventId(), completed.getOrderId(),
                    OrderCompletedIntegrationEvent.newBuilder().setOrderId(completed.getOrderId().toString()).build());
            default -> throw new IllegalArgumentException("Unsupported domain event " + event.getClass().getName());
        }
    }

    private void send(UUID eventId, UUID orderId, Message message) {
        var record = new ProducerRecord<>(topic, orderId.toString(), message.toByteArray());
        record.headers().add("event-type", message.getDescriptorForType().getName().getBytes(StandardCharsets.UTF_8));
        record.headers().add("event-id", eventId.toString().getBytes(StandardCharsets.UTF_8));

        try {
            kafka.send(record).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing order event " + orderId, exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Could not publish order event " + orderId, exception);
        }
    }
}
