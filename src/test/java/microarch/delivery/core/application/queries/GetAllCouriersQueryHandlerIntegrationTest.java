package microarch.delivery.core.application.queries;

import static microarch.delivery.fixtures.DeliveryFixtures.newCourier;
import static org.assertj.core.api.Assertions.assertThat;

import microarch.delivery.adapters.out.postgres.PostgresIntegrationTestBase;
import microarch.delivery.core.application.queries.dto.CourierDto;
import microarch.delivery.core.ports.CourierRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class GetAllCouriersQueryHandlerIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private GetAllCouriersQueryHandler handler;

    @Autowired
    private CourierRepository couriers;

    @Test
    void returnsEveryCourierAsDto() {
        var first = newCourier("Alex");
        var second = newCourier("Sam");
        couriers.add(first);
        couriers.add(second);

        assertThat(handler.handle()).containsExactlyInAnyOrder(
                new CourierDto(first.getId(), first.getName(), first.getLocation()),
                new CourierDto(second.getId(), second.getName(), second.getLocation()));
    }

    @Test
    void returnsEmptyListWhenNoCouriersExist() {
        assertThat(handler.handle()).isEmpty();
    }
}
