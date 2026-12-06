package microarch.delivery.core.domain.model.courier;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.stream.Stream;
import libs.errs.GeneralErrors;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.courier.Assignment.AssignmentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.util.ReflectionTestUtils;

class AssignmentTest {

    private static final UUID ORDER_ID = UUID.fromString("6e1d7031-f3d2-48b0-ab14-4143fca037ab");
    private static final Volume ORDER_VOLUME = Volume.mustCreate(5);
    private static final Location ORDER_LOCATION = Location.mustCreate(4, 5);

    @Test
    void createsAssignmentWithGeneratedIdAndAssignedStatus() {
        var result = Assignment.create(ORDER_ID, ORDER_VOLUME, ORDER_LOCATION);

        assertThat(result.isSuccess()).isTrue();
        var assignment = result.getValue();
        assertThat(assignment.getId()).isNotNull().isNotEqualTo(new UUID(0, 0));
        assertThat(assignment.getOrderId()).isEqualTo(ORDER_ID);
        assertThat(assignment.getVolume()).isEqualTo(ORDER_VOLUME);
        assertThat(assignment.getLocation()).isEqualTo(ORDER_LOCATION);
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.ASSIGNED);
    }

    @ParameterizedTest(name = "{0} is required")
    @MethodSource("missingRequiredFields")
    void rejectsMissingRequiredFields(String field, UUID orderId, Volume volume, Location location) {
        var result = Assignment.create(orderId, volume, location);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.valueIsRequired(field));
    }

    private static Stream<Arguments> missingRequiredFields() {
        return Stream.of(
                Arguments.of("orderId", null, ORDER_VOLUME, ORDER_LOCATION),
                Arguments.of("orderId", new UUID(0, 0), ORDER_VOLUME, ORDER_LOCATION),
                Arguments.of("volume", ORDER_ID, null, ORDER_LOCATION),
                Arguments.of("location", ORDER_ID, ORDER_VOLUME, null));
    }

    @Test
    void identifiesAssignmentsById() {
        var assignment = createAssignment();
        var otherAssignment = createAssignment();

        assertThat(otherAssignment.getId()).isNotEqualTo(assignment.getId());
        assertThat(otherAssignment).isNotEqualTo(assignment);

        var reloaded = new Assignment();
        ReflectionTestUtils.setField(reloaded, "id", assignment.getId());

        assertThat(reloaded).isEqualTo(assignment).hasSameHashCodeAs(assignment);
    }

    @ParameterizedTest
    @CsvSource({"4, 5", "3, 5", "5, 5", "4, 4", "4, 6"})
    void completesInSameCellOrOneStepAway(int courierX, int courierY) {
        var assignment = createAssignment();

        var result = assignment.complete(Location.mustCreate(courierX, courierY));

        assertThat(result.isSuccess()).isTrue();
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.COMPLETED);
    }

    @ParameterizedTest
    @CsvSource({"2, 5", "4, 7", "5, 6"})
    void rejectsCompletionMoreThanOneStepAway(int courierX, int courierY) {
        var assignment = createAssignment();

        var result = assignment.complete(Location.mustCreate(courierX, courierY));

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError().getCode()).isEqualTo("assignment.courier.too.far");
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.ASSIGNED);
    }

    @Test
    void rejectsMissingCourierLocation() {
        var assignment = createAssignment();

        var result = assignment.complete(null);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.valueIsRequired("courierLocation"));
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.ASSIGNED);
    }

    @Test
    void rejectsRepeatedCompletion() {
        var assignment = createAssignment();
        assignment.complete(ORDER_LOCATION).getOrElseThrow();

        var result = assignment.complete(ORDER_LOCATION);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError().getCode()).isEqualTo("assignment.already.completed");
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.COMPLETED);
    }

    private static Assignment createAssignment() {
        return Assignment.create(ORDER_ID, ORDER_VOLUME, ORDER_LOCATION).getValueOrThrow();
    }
}
