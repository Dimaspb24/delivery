package microarch.delivery.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.quartz.SimpleTrigger;

class QuartzConfigTest {

    private final QuartzConfig config = new QuartzConfig();

    @Test
    void usesConfiguredIntervalForRepeatTrigger() {
        var trigger = config.assignOrdersTrigger(config.assignOrdersJobDetail(), Duration.ofMillis(2400));

        assertThat(trigger).isInstanceOfSatisfying(SimpleTrigger.class, schedule -> {
            assertThat(schedule.getRepeatInterval()).isEqualTo(2_400);
            assertThat(schedule.getRepeatCount()).isEqualTo(SimpleTrigger.REPEAT_INDEFINITELY);
        });
    }

    @Test
    void rejectsIntervalsShorterThanOneMillisecond() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> config.assignOrdersTrigger(config.assignOrdersJobDetail(), Duration.ZERO))
                .withMessageContaining("app.jobs.assign-orders.interval");
    }
}
