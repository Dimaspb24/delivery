package microarch.delivery.adapters.in.kafka;

import com.google.protobuf.InvalidProtocolBufferException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import microarch.delivery.core.application.commands.CreateOrderCommand;
import microarch.delivery.core.application.commands.CreateOrderCommandHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import queues.basket.events.BasketEventsProto.BasketConfirmedIntegrationEvent;

@Component
@RequiredArgsConstructor
public class BasketEventsConsumer {

    private final CreateOrderCommandHandler handler;

    @KafkaListener(topics = "${app.kafka.basket-events-topic}")
    public void listen(byte[] message) throws InvalidProtocolBufferException {
        var event = BasketConfirmedIntegrationEvent.parseFrom(message);
        var orderId = UUID.fromString(event.getBasketId());
        var address = event.getAddress();
        var command = CreateOrderCommand.create(orderId, address.getCountry(), address.getCity(), address.getStreet(),
                address.getHouse(), address.getApartment(), event.getVolume());
        if (command.isFailure()) {
            throw new IllegalArgumentException("Invalid basket confirmation: " + command.getError().getCode());
        }

        var result = handler.handle(command.getValue());
        if (result.isFailure()) {
            throw new IllegalStateException("Could not create order " + orderId + ": " + result.getError().getCode());
        }
    }
}
