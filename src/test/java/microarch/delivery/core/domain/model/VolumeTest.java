package microarch.delivery.core.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import libs.errs.GeneralErrors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class VolumeTest {

    @ParameterizedTest
    @ValueSource(ints = { 0, 1, 5, Integer.MAX_VALUE })
    void createsNonNegativeVolume(int liters) {
        var result = Volume.create(liters);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue().getLiters()).isEqualTo(liters);
    }

    @ParameterizedTest
    @ValueSource(ints = { -1, Integer.MIN_VALUE })
    void rejectsNegativeVolume(int liters) {
        var result = Volume.create(liters);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.valueMustBeGreaterOrEqual("liters", liters, 0));
    }

    @Test
    void comparesVolumesByLiters() {
        var volume = Volume.mustCreate(5);
        var sameVolume = Volume.mustCreate(5);

        assertThat(volume).isEqualTo(sameVolume).hasSameHashCodeAs(sameVolume).isNotEqualTo(Volume.mustCreate(6));
    }
}
