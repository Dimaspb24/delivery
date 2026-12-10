package microarch.delivery.core.application.commands;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.domain.model.courier.Courier;

public interface AssignOrderCommandHandler {

    Result<Courier, Error> handle();

    final class Errors {

        private Errors() {
        }

        public static Error noCreatedOrder() {
            return Error.of("dispatch.no.created.order", "No created order is available for dispatch.");
        }

        public static Error noEligibleCourier() {
            return Error.of("dispatch.assignment.no.eligible.courier", "No courier has enough capacity to take the order.");
        }
    }
}
