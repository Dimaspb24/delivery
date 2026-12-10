package microarch.delivery.adapters.out.grpc;

import clients.geo.GeoGrpc;
import clients.geo.GeoProto.GetGeolocationRequest;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.TimeUnit;
import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.ApplicationProperties;
import microarch.delivery.core.domain.model.Address;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.ports.GeoClient;
import org.springframework.stereotype.Service;

@Service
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
        var reply = stub.withDeadlineAfter(timeoutNanos, TimeUnit.NANOSECONDS).getGeolocation(request);
        if (!reply.hasLocation()) {
            throw new IllegalStateException("Geo response does not contain a delivery location");
        }

        var coordinates = reply.getLocation();
        return Location.create(coordinates.getX(), coordinates.getY());
    }

    @PreDestroy
    public void shutdown() {
        channel.shutdown();
    }
}
