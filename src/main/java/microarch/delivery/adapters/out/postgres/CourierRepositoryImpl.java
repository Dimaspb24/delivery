package microarch.delivery.adapters.out.postgres;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.ports.CourierRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
public class CourierRepositoryImpl implements CourierRepository {

    private final CourierJpaRepository jpa;

    public CourierRepositoryImpl(CourierJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void add(Courier courier) {
        if (jpa.existsById(courier.getId())) {
            throw new DataIntegrityViolationException("Courier already exists: " + courier.getId());
        }
        jpa.save(courier);
    }

    @Override
    public void update(Courier courier) {
        if (!jpa.existsById(courier.getId())) {
            throw new EntityNotFoundException("Courier not found: " + courier.getId());
        }
        jpa.save(courier);
    }

    @Override
    public Optional<Courier> findById(UUID courierId) {
        return jpa.findById(courierId);
    }

    @Override
    public Optional<Courier> findByIdForUpdate(UUID courierId) {
        return jpa.findByIdForUpdate(courierId);
    }

    @Override
    public List<Courier> findAll() {
        return jpa.findAll();
    }
}
