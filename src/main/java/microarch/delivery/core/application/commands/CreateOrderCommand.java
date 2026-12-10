package microarch.delivery.core.application.commands;

import java.util.UUID;
import libs.errs.Error;
import libs.errs.Guard;
import libs.errs.Result;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import microarch.delivery.core.domain.model.Address;
import microarch.delivery.core.domain.model.Volume;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class CreateOrderCommand {

    private final UUID orderId;
    private final Address address;
    private final Volume volume;

    public static Result<CreateOrderCommand, Error> create(UUID orderId, String country, String city, String street,
            String house, String apartment, int volume) {
        var error = Guard.againstNullOrEmpty(orderId, "orderId");
        if (error != null) {
            return Result.failure(error);
        }

        return Address.create(country, city, street, house, apartment)
                .flatMap(address -> Volume.create(volume)
                        .map(validVolume -> new CreateOrderCommand(orderId, address, validVolume)));
    }
}
