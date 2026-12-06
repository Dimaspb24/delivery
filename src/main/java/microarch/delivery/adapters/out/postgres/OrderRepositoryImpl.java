package microarch.delivery.adapters.out.postgres;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class OrderRepositoryImpl implements OrderRepository {

    private final OrderJpaRepository jpa;

    public OrderRepositoryImpl(OrderJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void add(Order order) {
        if (jpa.existsById(order.getId())) {
            throw new DataIntegrityViolationException("Order already exists: " + order.getId());
        }
        jpa.save(order);
    }

    @Override
    @Transactional
    public void addIfAbsent(Order order) {
        var location = order.getLocation();
        jpa.insertIfAbsent(order.getId(), location.getX(), location.getY(), order.getVolume().getLiters(),
                order.getStatus().name());
    }

    @Override
    public void update(Order order) {
        if (!jpa.existsById(order.getId())) {
            throw new EntityNotFoundException("Order not found: " + order.getId());
        }
        jpa.save(order);
    }

    @Override
    public Optional<Order> findById(UUID orderId) {
        return jpa.findById(orderId);
    }

    @Override
    public Optional<Order> findAnyCreated() {
        return jpa.findFirstByStatus(Order.Status.CREATED);
    }

    @Override
    public List<Order> findAllAssigned() {
        return jpa.findAllByStatus(Order.Status.ASSIGNED);
    }
}
