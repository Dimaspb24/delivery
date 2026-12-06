package microarch.delivery.core.domain.model.courier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import libs.errs.GeneralErrors;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.domain.model.Volume;
import microarch.delivery.core.domain.model.courier.Assignment.AssignmentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CourierTest {

    private static final String NAME = "Маша";
    private static final Location START = Location.mustCreate(4, 5);
    private static final UUID FIRST_ORDER = UUID.fromString("688d9f14-8f02-4c0d-a209-67e6eccec9d3");
    private static final UUID SECOND_ORDER = UUID.fromString("683fd648-dd5d-4405-a288-39b83bedfbff");

    @Test
    void createsCourierWithTwentyLitersOfCapacity() {
        var result = Courier.create(NAME, START);

        assertThat(result.isSuccess()).isTrue();
        var courier = result.getValue();
        assertThat(courier.getId()).isNotNull().isNotEqualTo(new UUID(0, 0));
        assertThat(courier.getName()).isEqualTo(NAME);
        assertThat(courier.getLocation()).isEqualTo(START);
        assertThat(courier.getMaxVolume()).isEqualTo(Volume.mustCreate(20));
        assertThat(courier.getAssignments()).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "  ")
    void rejectsMissingName(String name) {
        var result = Courier.create(name, START);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.valueIsRequired("name"));
    }

    @Test
    void rejectsMissingLocation() {
        var result = Courier.create(NAME, null);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.valueIsRequired("location"));
    }

    @Test
    void assignsOrdersUpToCapacityAndPreservesOrderDetails() {
        var courier = createCourier();
        var firstVolume = Volume.mustCreate(13);
        var secondVolume = Volume.mustCreate(7);
        var deliveryLocation = Location.mustCreate(8, 1);

        courier.assignOrder(FIRST_ORDER, firstVolume, deliveryLocation).getOrElseThrow();
        assertThat(courier.canTakeOrder(secondVolume)).isTrue();
        courier.assignOrder(SECOND_ORDER, secondVolume, START).getOrElseThrow();

        assertThat(courier.getAssignments()).hasSize(2);
        var firstAssignment = courier.getAssignments().getFirst();
        assertThat(firstAssignment.getOrderId()).isEqualTo(FIRST_ORDER);
        assertThat(firstAssignment.getVolume()).isEqualTo(firstVolume);
        assertThat(firstAssignment.getLocation()).isEqualTo(deliveryLocation);
        assertThat(firstAssignment.getStatus()).isEqualTo(AssignmentStatus.ASSIGNED);
        assertThat(courier.canTakeOrder(Volume.mustCreate(1))).isFalse();
        assertThatThrownBy(() -> courier.getAssignments().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void rejectsExceedingCapacityWithoutAddingAnAssignment() {
        var courier = createCourier();
        courier.assignOrder(FIRST_ORDER, Volume.mustCreate(13), START).getOrElseThrow();
        var tooLarge = Volume.mustCreate(8);

        assertThat(courier.canTakeOrder(tooLarge)).isFalse();
        assertThat(courier.canTakeOrder(Volume.mustCreate(Integer.MAX_VALUE))).isFalse();
        assertThat(courier.canTakeOrder(null)).isFalse();
        var result = courier.assignOrder(SECOND_ORDER, tooLarge, START);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Courier.Errors.capacityExceeded());
        assertThat(courier.getAssignments()).hasSize(1);
    }

    @Test
    void rejectsAssigningTheSameOrderTwice() {
        var courier = createCourier();
        var volume = Volume.mustCreate(5);
        courier.assignOrder(FIRST_ORDER, volume, START).getOrElseThrow();

        var result = courier.assignOrder(FIRST_ORDER, volume, START);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Courier.Errors.orderAlreadyAssigned());
        assertThat(courier.getAssignments()).hasSize(1);
    }

    @Test
    void rejectsInvalidOrderDetailsWithoutAddingAnAssignment() {
        var courier = createCourier();
        var result = courier.assignOrder(FIRST_ORDER, null, START);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.valueIsRequired("volume"));
        assertThat(courier.getAssignments()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({ "4, 5", "3, 5", "5, 5", "4, 4", "4, 6" })
    void completesAnAssignmentInTheSameOrAnAdjacentCellAndFreesCapacity(int x, int y) {
        var courier = createCourier();
        var fullCapacity = Volume.mustCreate(20);
        courier.assignOrder(FIRST_ORDER, fullCapacity, Location.mustCreate(x, y)).getOrElseThrow();
        assertThat(courier.canTakeOrder(fullCapacity)).isFalse();

        var result = courier.completeAssignment(FIRST_ORDER);

        assertThat(result.isSuccess()).isTrue();
        assertThat(courier.getAssignments().getFirst().getStatus()).isEqualTo(AssignmentStatus.COMPLETED);
        assertThat(courier.canTakeOrder(fullCapacity)).isTrue();
    }

    @Test
    void completingUsesCurrentCourierLocation() {
        var courier = createCourier();
        courier.assignOrder(FIRST_ORDER, Volume.mustCreate(20), Location.mustCreate(5, 6)).getOrElseThrow();

        var tooFar = courier.completeAssignment(FIRST_ORDER);

        assertThat(tooFar.isFailure()).isTrue();
        assertThat(tooFar.getError().getCode()).isEqualTo("assignment.courier.too.far");
        assertThat(courier.getAssignments().getFirst().getStatus()).isEqualTo(AssignmentStatus.ASSIGNED);

        courier.moveTo(Location.mustCreate(5, 5)).getOrElseThrow();
        courier.completeAssignment(FIRST_ORDER).getOrElseThrow();
        var repeated = courier.completeAssignment(FIRST_ORDER);

        assertThat(repeated.isFailure()).isTrue();
        assertThat(repeated.getError().getCode()).isEqualTo("assignment.already.completed");
    }

    @Test
    void rejectsCompletingMissingOrInvalidOrder() {
        var courier = createCourier();

        var missing = courier.completeAssignment(FIRST_ORDER);
        var invalid = courier.completeAssignment(null);

        assertThat(missing.isFailure()).isTrue();
        assertThat(missing.getError()).isEqualTo(Courier.Errors.assignmentNotFound(FIRST_ORDER));
        assertThat(invalid.isFailure()).isTrue();
        assertThat(invalid.getError()).isEqualTo(GeneralErrors.valueIsRequired("orderId"));
    }

    @ParameterizedTest
    @CsvSource({ "4, 5", "5, 5", "3, 5", "4, 4", "4, 6" })
    void movesAtMostOneStep(int x, int y) {
        var courier = createCourier();
        var destination = Location.mustCreate(x, y);

        var result = courier.moveTo(destination);

        assertThat(result.isSuccess()).isTrue();
        assertThat(courier.getLocation()).isEqualTo(destination);
    }

    @ParameterizedTest
    @CsvSource({ "6, 5", "4, 7", "5, 6" })
    void rejectsMovesOfTwoSteps(int x, int y) {
        var courier = createCourier();

        var result = courier.moveTo(Location.mustCreate(x, y));

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Courier.Errors.moveTooFar());
        assertThat(courier.getLocation()).isEqualTo(START);
    }

    @Test
    void rejectsMissingDestination() {
        var courier = createCourier();

        var result = courier.moveTo(null);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.valueIsRequired("destination"));
        assertThat(courier.getLocation()).isEqualTo(START);
    }

    private static Courier createCourier() {
        return Courier.create(NAME, START).getValueOrThrow();
    }
}
