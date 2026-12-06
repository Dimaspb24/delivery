package microarch.delivery.core.application.queries;

import java.util.List;
import microarch.delivery.core.application.queries.dto.OrderDto;

public interface GetNotCompletedOrdersQueryHandler {

    List<OrderDto> handle(GetNotCompletedOrdersQuery query);
}
