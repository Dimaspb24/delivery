package libs.types;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class UuidV7Test {

    private static final String VALID_UUID = "01890f4b-1ec7-7cc2-98c4-dc0c0c07398f";

    @Test
    void wrapsAndUnwrapsUuidWithoutChangingItsValue() {
        var javaUuid = UUID.fromString(VALID_UUID);
        var uuid = UuidV7.fromString(VALID_UUID);

        assertThat(uuid).isEqualTo(UuidV7.fromJavaUUID(javaUuid));
        assertThat(uuid.javaUUID()).isEqualTo(javaUuid);
        assertThat(uuid).hasToString(VALID_UUID);
    }

    @Test
    void generatesValidDistinctUuidV7Values() {
        var first = UuidV7.generate();
        var second = UuidV7.generate();

        assertThat(first.javaUUID().version()).isEqualTo(7);
        assertThat(first.javaUUID().variant()).isEqualTo(2);
        assertThat(first).isNotEqualTo(second);
    }

    @ParameterizedTest
    @ValueSource(strings = {"00000000-0000-0000-0000-000000000000", "6e1d7031-f3d2-48b0-ab14-4143fca037ab",
            "01890f4b-1ec7-7cc2-18c4-dc0c0c07398f"})
    void rejectsOtherUuidVersionsAndVariants(String value) {
        assertThatThrownBy(() -> UuidV7.fromString(value)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void sortsByUnsignedUuidBits() {
        var earlier = UuidV7.fromString("7fffffff-ffff-7000-8000-000000000000");
        var later = UuidV7.fromString("80000000-0000-7000-8000-000000000000");

        assertThat(earlier).isLessThan(later);
    }
}
