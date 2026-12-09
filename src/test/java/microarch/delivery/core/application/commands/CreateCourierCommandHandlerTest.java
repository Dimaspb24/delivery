package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.ports.CourierRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CreateCourierCommandHandlerTest {

    private final CourierRepository couriers = mock(CourierRepository.class);
    private final CreateCourierCommandHandler handler = new CreateCourierCommandHandlerImpl(couriers);

    @Test
    void savesCourierAtStartingLocationAndReturnsItsId() {
        var command = CreateCourierCommand.create("Alex").getValueOrThrow();

        var result = handler.handle(command);

        var captured = ArgumentCaptor.forClass(Courier.class);
        verify(couriers).add(captured.capture());
        var courier = captured.getValue();
        assertThat(courier.getId()).isEqualTo(result.getValueOrThrow());
        assertThat(courier.getName()).isEqualTo("Alex");
        assertThat(courier.getLocation()).isEqualTo(Location.mustCreate(1, 1));
    }
}
