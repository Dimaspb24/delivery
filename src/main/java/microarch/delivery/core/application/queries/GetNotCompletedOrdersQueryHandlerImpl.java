package microarch.delivery.core.application.queries;

import jakarta.persistence.EntityManager;
import java.util.List;
import microarch.delivery.core.application.queries.dto.OrderDto;
import microarch.delivery.core.domain.model.order.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetNotCompletedOrdersQueryHandlerImpl implements GetNotCompletedOrdersQueryHandler {

    private final EntityManager entityManager;

    public GetNotCompletedOrdersQueryHandlerImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderDto> handle(GetNotCompletedOrdersQuery query) {
        return entityManager.createQuery("""
                SELECT new microarch.delivery.core.application.queries.dto.OrderDto(o.id, o.location)
                FROM Order o
                WHERE o.status IN :statuses
                """, OrderDto.class)
                .setParameter("statuses", List.of(Order.Status.CREATED, Order.Status.ASSIGNED))
                .getResultList();
    }
}
