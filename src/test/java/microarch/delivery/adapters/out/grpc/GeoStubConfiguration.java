package microarch.delivery.adapters.out.grpc;

import clients.geo.GeoGrpc;
import clients.geo.GeoProto.GetGeolocationReply;
import clients.geo.GeoProto.GetGeolocationRequest;
import clients.geo.GeoProto.Location;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.stub.StreamObserver;
import java.io.IOException;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

@TestConfiguration(proxyBeanMethods = false)
public class GeoStubConfiguration {

    public static final String KNOWN_STREET = "Серверная";
    public static final String UNAVAILABLE_STREET = "Unavailable";
    public static final String MISSING_LOCATION_STREET = "Missing location";
    public static final String INVALID_LOCATION_STREET = "Invalid location";
    static final String ZERO_LOCATION_STREET = "Zero location";

    @Bean(destroyMethod = "shutdownNow")
    public Server geoStubServer() throws IOException {
        return NettyServerBuilder.forPort(0).addService(new GeoGrpc.GeoImplBase() {
            @Override
            public void getGeolocation(GetGeolocationRequest request, StreamObserver<GetGeolocationReply> observer) {
                switch (request.getStreet()) {
                    case KNOWN_STREET -> reply(observer, 6, 6);
                    case ZERO_LOCATION_STREET -> reply(observer, 0, 0);
                    case INVALID_LOCATION_STREET -> reply(observer, 11, 6);
                    case MISSING_LOCATION_STREET -> {
                        observer.onNext(GetGeolocationReply.getDefaultInstance());
                        observer.onCompleted();
                    }
                    case UNAVAILABLE_STREET -> observer.onError(Status.UNAVAILABLE.asRuntimeException());
                    default -> reply(observer, 4, 5);
                }
            }
        }).build().start();
    }

    @Bean
    DynamicPropertyRegistrar geoStubProperties(Server geoStubServer) {
        return registry -> {
            registry.add("app.grpc.geo-service.host", () -> "localhost");
            registry.add("app.grpc.geo-service.port", geoStubServer::getPort);
        };
    }

    private static void reply(StreamObserver<GetGeolocationReply> observer, int x, int y) {
        var location = Location.newBuilder().setX(x).setY(y).build();
        observer.onNext(GetGeolocationReply.newBuilder().setLocation(location).build());
        observer.onCompleted();
    }
}
