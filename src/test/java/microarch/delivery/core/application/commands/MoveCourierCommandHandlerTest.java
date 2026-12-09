package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import libs.errs.GeneralErrors;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.ports.CourierRepository;
import org.junit.jupiter.api.Test;

class MoveCourierCommandHandlerTest {

    private final CourierRepository couriers = mock(CourierRepository.class);
    private final MoveCourierCommandHandler handler = new MoveCourierCommandHandlerImpl(couriers);
    private final Location startingLocation = Location.mustCreate(1, 1);
    private final Courier courier = Courier.create("Alex", startingLocation).getValueOrThrow();

    @Test
    void movesCourierOneStepAndSavesIt() {
        var destination = Location.mustCreate(2, 1);
        when(couriers.findById(courier.getId())).thenReturn(Optional.of(courier));
        var command = MoveCourierCommand.create(courier.getId(), destination).getValueOrThrow();

        var result = handler.handle(command);

        assertThat(result.isSuccess()).isTrue();
        assertThat(courier.getLocation()).isEqualTo(destination);
        verify(couriers).update(courier);
    }

    @Test
    void rejectsMovingTooFarWithoutSavingCourier() {
        when(couriers.findById(courier.getId())).thenReturn(Optional.of(courier));
        var command = MoveCourierCommand.create(courier.getId(), Location.mustCreate(2, 2)).getValueOrThrow();

        var result = handler.handle(command);

        assertThat(result.getError()).isEqualTo(Courier.Errors.moveTooFar());
        assertThat(courier.getLocation()).isEqualTo(startingLocation);
        verify(couriers, never()).update(courier);
    }

    @Test
    void returnsNotFoundForMissingCourier() {
        var courierId = UUID.randomUUID();
        var command = MoveCourierCommand.create(courierId, startingLocation).getValueOrThrow();

        var result = handler.handle(command);

        assertThat(result.getError()).isEqualTo(GeneralErrors.notFound("courier", courierId));
    }
}
