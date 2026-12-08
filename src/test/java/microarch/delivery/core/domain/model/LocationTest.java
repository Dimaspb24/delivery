package microarch.delivery.core.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.stream.Stream;
import libs.errs.DomainInvariantException;
import libs.errs.GeneralErrors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class LocationTest {

    @ParameterizedTest
    @CsvSource(useHeadersInDisplayName = true, textBlock = """
            x, y
            0, 0
            1, 1
            1, 10
            10, 1
            10, 10
            4, 9
            2147483647, 11
            """)
    void createsLocationWithNonNegativeCoordinates(int x, int y) {
        var result = Location.create(x, y);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue().getX()).isEqualTo(x);
        assertThat(result.getValue().getY()).isEqualTo(y);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, Integer.MIN_VALUE})
    void rejectsNegativeX(int x) {
        var result = Location.create(x, 5);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.valueMustBeGreaterOrEqual("x", x, 0));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, Integer.MIN_VALUE})
    void rejectsNegativeY(int y) {
        var result = Location.create(5, y);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.valueMustBeGreaterOrEqual("y", y, 0));
    }

    @Test
    void mustCreateThrowsForInvalidCoordinates() {
        assertThatThrownBy(() -> Location.mustCreate(-1, 5)).isInstanceOf(DomainInvariantException.class);
    }

    @Test
    void locationsWithSameCoordinatesAreEqualAndHaveSameHashCode() {
        var first = Location.mustCreate(4, 9);
        var second = Location.mustCreate(4, 9);

        assertThat(first).isNotSameAs(second).isEqualTo(second).hasSameHashCodeAs(second);
    }

    @Test
    void bothCoordinatesDetermineEquality() {
        var location = Location.mustCreate(4, 9);

        assertThat(location).isNotEqualTo(Location.mustCreate(2, 9))
                .isNotEqualTo(Location.mustCreate(4, 6))
                .isNotEqualTo(Location.mustCreate(9, 4));
    }

    @ParameterizedTest(name = "{0}: {1} → {2}, expected distance {3}")
    @MethodSource("routes")
    void countsHorizontalAndVerticalStepsInBothDirections(String scenario, Location from, Location to,
            long expectedSteps) {
        assertThat(from.distanceTo(to)).isEqualTo(expectedSteps);
        assertThat(to.distanceTo(from)).isEqualTo(expectedSteps);
    }

    private static Stream<Arguments> routes() {
        var courier = Location.mustCreate(4, 9);

        return Stream.of(
                Arguments.of("Route from the assignment", courier, Location.mustCreate(2, 6), 5),
                Arguments.of("Opposite directions on the axes", Location.mustCreate(2, 9), Location.mustCreate(4, 6),
                        5),
                Arguments.of("Same cell", courier, Location.mustCreate(4, 9), 0),
                Arguments.of("Horizontal neighbor", courier, Location.mustCreate(5, 9), 1),
                Arguments.of("Vertical neighbor", courier, Location.mustCreate(4, 8), 1),
                Arguments.of("Opposite corners", Location.mustCreate(1, 1), Location.mustCreate(10, 10), 18),
                Arguments.of("Distance exceeds int range", Location.mustCreate(0, 0),
                        Location.mustCreate(Integer.MAX_VALUE, Integer.MAX_VALUE), 2L * Integer.MAX_VALUE));
    }
}
