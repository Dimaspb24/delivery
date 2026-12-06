package microarch.delivery.core.application.commands;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import libs.errs.GeneralErrors;
import org.junit.jupiter.api.Test;

class CompleteOrderCommandTest {

    @Test
    void completeOrderRequiresCourierAndOrderIds() {
        assertThat(CompleteOrderCommand.create(null, UUID.randomUUID()).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("courierId"));
        assertThat(CompleteOrderCommand.create(UUID.randomUUID(), new UUID(0, 0)).getError())
                .isEqualTo(GeneralErrors.valueIsRequired("orderId"));
    }
}
