package microarch.delivery.adapters.out.grpc;

import clients.geo.GeoGrpc;
import clients.geo.GeoProto.GetGeolocationRequest;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.TimeUnit;
import libs.errs.Error;
import libs.errs.Result;
import lombok.extern.slf4j.Slf4j;
import microarch.delivery.ApplicationProperties;
import microarch.delivery.core.domain.model.Address;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.ports.GeoClient;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class GeoClientImpl implements GeoClient {

    private final ManagedChannel channel;
    private final GeoGrpc.GeoBlockingStub stub;
    private final long timeoutNanos;

    public GeoClientImpl(ApplicationProperties properties) {
        var config = properties.getGrpc().getGeoService();
        this.timeoutNanos = config.getTimeout().toNanos();
        if (timeoutNanos <= 0) {
            throw new IllegalArgumentException("app.grpc.geo-service.timeout must be positive");
        }
        this.channel = ManagedChannelBuilder.forAddress(config.getHost(), config.getPort()).usePlaintext().build();
        this.stub = GeoGrpc.newBlockingStub(channel);
    }

    @Override
    public Result<Location, Error> getLocation(Address address) {
        var request = GetGeolocationRequest.newBuilder().setStreet(address.getStreet()).build();
        try {
            var reply = stub.withDeadlineAfter(timeoutNanos, TimeUnit.NANOSECONDS).getGeolocation(request);
            if (!reply.hasLocation()) {
                return Result.failure(Errors.invalidResponse());
            }

            var coordinates = reply.getLocation();
            var location = Location.create(coordinates.getX(), coordinates.getY());
            return location.isFailure() ? Result.failure(Errors.invalidResponse()) : location;
        } catch (StatusRuntimeException exception) {
            log.warn("Geo lookup failed with gRPC status {}", exception.getStatus().getCode());
            return Result.failure(Errors.unavailable());
        }
    }

    @PreDestroy
    public void shutdown() {
        channel.shutdown();
    }
}
