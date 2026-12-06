package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import libs.errs.GeneralErrors;
import microarch.delivery.core.domain.model.Location;
import org.junit.jupiter.api.Test;

class CommandValidationTest {

    @Test
    void createOrderRequiresAnIdAndEveryAddressField() {
        var orderId = UUID.randomUUID();

        assertThat(CreateOrderCommand.create(null, "Spain", "Madrid", "Calle Mayor", "10", "2", 5).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("orderId"));
        assertThat(CreateOrderCommand.create(orderId, "", "Madrid", "Calle Mayor", "10", "2", 5).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("country"));
        assertThat(CreateOrderCommand.create(orderId, "Spain", "", "Calle Mayor", "10", "2", 5).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("city"));
        assertThat(CreateOrderCommand.create(orderId, "Spain", "Madrid", "", "10", "2", 5).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("street"));
        assertThat(CreateOrderCommand.create(orderId, "Spain", "Madrid", "Calle Mayor", "", "2", 5).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("house"));
        assertThat(CreateOrderCommand.create(orderId, "Spain", "Madrid", "Calle Mayor", "10", "", 5).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("apartment"));
    }

    @Test
    void createOrderRejectsNegativeVolume() {
        var result = CreateOrderCommand.create(UUID.randomUUID(), "Spain", "Madrid", "Calle Mayor", "10", "2", -1);

        assertThat(result.getError()).isEqualTo(GeneralErrors.valueMustBeGreaterOrEqual("liters", -1, 0));
    }

    @Test
    void createCourierRequiresName() {
        assertThat(CreateCourierCommand.create(" ").getError()).isEqualTo(GeneralErrors.valueIsRequired("name"));
    }

    @Test
    void moveCourierRequiresAnIdAndLocation() {
        assertThat(MoveCourierCommand.create(new UUID(0, 0), Location.mustCreate(1, 1)).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("courierId"));
        assertThat(MoveCourierCommand.create(UUID.randomUUID(), null).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("location"));
    }

    @Test
    void completeOrderRequiresCourierAndOrderIds() {
        assertThat(CompleteOrderCommand.create(null, UUID.randomUUID()).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("courierId"));
        assertThat(CompleteOrderCommand.create(UUID.randomUUID(), new UUID(0, 0)).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("orderId"));
    }
}
