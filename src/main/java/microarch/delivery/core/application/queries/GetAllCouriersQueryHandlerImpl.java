package microarch.delivery.core.application.queries;

import jakarta.persistence.EntityManager;
import java.util.List;
import microarch.delivery.core.application.queries.dto.CourierDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetAllCouriersQueryHandlerImpl implements GetAllCouriersQueryHandler {

    private final EntityManager entityManager;

    public GetAllCouriersQueryHandlerImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourierDto> handle(GetAllCouriersQuery query) {
        return entityManager.createQuery("""
                SELECT new microarch.delivery.core.application.queries.dto.CourierDto(c.id, c.name, c.location)
                FROM Courier c
                """, CourierDto.class).getResultList();
    }
}
