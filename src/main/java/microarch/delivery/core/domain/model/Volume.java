package microarch.delivery.core.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.List;
import libs.ddd.ValueObject;
import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.Result;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Embeddable
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class Volume extends ValueObject<Volume> {

    @Column(name = "volume")
    private final int liters;

    protected Volume() {
        this(1);
    }

    public static Result<Volume, Error> create(int liters) {
        if (liters < 0) {
            return Result.failure(GeneralErrors.valueMustBeGreaterOrEqual("liters", liters, 0));
        }

        return Result.success(new Volume(liters));
    }

    public static Volume mustCreate(int liters) {
        return create(liters).getValueOrThrow();
    }

    public boolean canFit(Volume additionalVolume, List<Volume> occupiedVolumes) {
        long totalLiters = additionalVolume.liters;
        for (Volume occupiedVolume : occupiedVolumes) {
            totalLiters += occupiedVolume.liters;
        }
        return totalLiters <= liters;
    }

    @Override
    protected Iterable<Object> equalityComponents() {
        return List.of(liters);
    }
}
