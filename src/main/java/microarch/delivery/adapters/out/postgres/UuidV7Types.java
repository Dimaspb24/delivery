package microarch.delivery.adapters.out.postgres;

import java.util.function.Function;
import libs.types.UuidV7;
import microarch.delivery.core.domain.model.courier.AssignmentId;
import microarch.delivery.core.domain.model.order.OrderId;
import org.hibernate.boot.model.TypeContributions;
import org.hibernate.boot.model.TypeContributor;
import org.hibernate.service.ServiceRegistry;
import org.hibernate.type.descriptor.WrapperOptions;
import org.hibernate.type.descriptor.java.AbstractClassJavaType;
import org.hibernate.type.descriptor.java.ImmutableMutabilityPlan;
import org.hibernate.type.descriptor.java.UUIDJavaType;
import org.hibernate.type.descriptor.jdbc.JdbcType;
import org.hibernate.type.descriptor.jdbc.JdbcTypeIndicators;

public final class UuidV7Types implements TypeContributor {

    @Override
    public void contribute(TypeContributions contributions, ServiceRegistry serviceRegistry) {
        contributions.contributeJavaType(new UuidV7JavaType<>(AssignmentId.class, AssignmentId::value, AssignmentId::new));
        contributions.contributeJavaType(new UuidV7JavaType<>(OrderId.class, OrderId::value, OrderId::new));
    }

    private static final class UuidV7JavaType<T> extends AbstractClassJavaType<T> {

        private final Function<T, UuidV7> toUuid;
        private final Function<UuidV7, T> fromUuid;

        private UuidV7JavaType(Class<T> idType, Function<T, UuidV7> toUuid, Function<UuidV7, T> fromUuid) {
            super(idType, ImmutableMutabilityPlan.instance());
            this.toUuid = toUuid;
            this.fromUuid = fromUuid;
        }

        @Override
        public JdbcType getRecommendedJdbcType(JdbcTypeIndicators indicators) {
            return UUIDJavaType.INSTANCE.getRecommendedJdbcType(indicators);
        }

        @Override
        public String toString(T value) {
            return toUuid.apply(value).toString();
        }

        @Override
        public T fromString(CharSequence value) {
            return fromUuid.apply(UuidV7.fromString(value.toString()));
        }

        @Override
        public <X> X unwrap(T value, Class<X> type, WrapperOptions options) {
            if (value == null || type == getJavaTypeClass()) {
                return type.cast(value);
            }

            return UUIDJavaType.INSTANCE.unwrap(toUuid.apply(value).javaUUID(), type, options);
        }

        @Override
        public <X> T wrap(X value, WrapperOptions options) {
            if (value == null || getJavaTypeClass().isInstance(value)) {
                return getJavaTypeClass().cast(value);
            }

            return fromUuid.apply(UuidV7.fromJavaUUID(UUIDJavaType.INSTANCE.wrap(value, options)));
        }
    }
}
