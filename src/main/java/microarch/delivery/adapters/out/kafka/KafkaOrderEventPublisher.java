package microarch.delivery.adapters.out.kafka;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import microarch.delivery.core.ports.OrderEventPublisher;
import microarch.delivery.core.ports.OrderIntegrationEvent;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import queues.order.events.OrderEventsProto.OrderAssignedIntegrationEvent;
import queues.order.events.OrderEventsProto.OrderCompletedIntegrationEvent;

@Component
public class KafkaOrderEventPublisher implements OrderEventPublisher {

    private final KafkaTemplate<String, byte[]> kafka;
    private final String topic;

    public KafkaOrderEventPublisher(KafkaTemplate<String, byte[]> kafka,
            @Value("${app.kafka.order-events-topic}") String topic) {
        this.kafka = kafka;
        this.topic = topic;
    }

    @Override
    public void publish(OrderIntegrationEvent event) {
        var orderId = event.orderId().toString();
        var message = switch (event.type()) {
            case ASSIGNED -> OrderAssignedIntegrationEvent.newBuilder().setOrderId(orderId).build();
            case COMPLETED -> OrderCompletedIntegrationEvent.newBuilder().setOrderId(orderId).build();
        };
        var record = new ProducerRecord<>(topic, orderId, message.toByteArray());
        record.headers().add("event-type", message.getDescriptorForType().getName().getBytes(StandardCharsets.UTF_8));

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
