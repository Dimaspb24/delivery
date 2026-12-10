package microarch.delivery.adapters.out.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.junit.jupiter.api.Assertions.assertTimeout;

import clients.geo.GeoGrpc;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import java.io.IOException;
import java.time.Duration;
import libs.errs.GeneralErrors;
import microarch.delivery.ApplicationProperties;
import microarch.delivery.core.domain.model.Address;
import microarch.delivery.core.domain.model.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GeoClientImplIntegrationTest {

    private Server server;
    private GeoClientImpl client;

    @AfterEach
    void shutdown() {
        if (client != null) {
            client.shutdown();
        }
        if (server != null) {
            server.shutdownNow();
        }
    }

    @Test
    void requestsLocationByStreet() throws IOException {
        var adapter = connect(new GeoStubConfiguration().geoStubServer(), Duration.ofSeconds(2));

        assertThat(adapter.getLocation(address(GeoStubConfiguration.KNOWN_STREET)).getValueOrThrow())
                .isEqualTo(Location.mustCreate(6, 6));
    }

    @ParameterizedTest
    @CsvSource({GeoStubConfiguration.INVALID_LOCATION_STREET + ",11", GeoStubConfiguration.ZERO_LOCATION_STREET + ",0"})
    void preservesTheSpecificLocationError(String street, int x) throws IOException {
        var adapter = connect(new GeoStubConfiguration().geoStubServer(), Duration.ofSeconds(2));
        var expected = GeneralErrors.valueIsOutOfRange("x", x, 1, 10);

        assertThat(adapter.getLocation(address(street)).getError()).isEqualTo(expected);
    }

    @Test
    void treatsMissingLocationAsATechnicalFailure() throws IOException {
        var adapter = connect(new GeoStubConfiguration().geoStubServer(), Duration.ofSeconds(2));

        assertThatExceptionOfType(IllegalStateException.class)
                .isThrownBy(() -> adapter.getLocation(address(GeoStubConfiguration.MISSING_LOCATION_STREET)))
                .withMessage("Geo response does not contain a delivery location");
    }

    @Test
    void propagatesGrpcUnavailableStatus() throws IOException {
        var adapter = connect(new GeoStubConfiguration().geoStubServer(), Duration.ofSeconds(2));

        assertThatExceptionOfType(StatusRuntimeException.class)
                .isThrownBy(() -> adapter.getLocation(address(GeoStubConfiguration.UNAVAILABLE_STREET)))
                .satisfies(failure -> assertThat(failure.getStatus().getCode()).isEqualTo(Status.Code.UNAVAILABLE));
    }

    @Test
    void stopsWaitingAtTheConfiguredDeadline() throws IOException {
        var unresponsiveServer = NettyServerBuilder.forPort(0).addService(new GeoGrpc.GeoImplBase() {
            @Override
            public void getGeolocation(clients.geo.GeoProto.GetGeolocationRequest request,
                    io.grpc.stub.StreamObserver<clients.geo.GeoProto.GetGeolocationReply> observer) {
            }
        }).build().start();
        var adapter = connect(unresponsiveServer, Duration.ofMillis(100));

        assertTimeout(Duration.ofSeconds(1), () -> assertThatExceptionOfType(StatusRuntimeException.class)
                .isThrownBy(() -> adapter.getLocation(address(GeoStubConfiguration.KNOWN_STREET)))
                .satisfies(failure -> assertThat(failure.getStatus().getCode()).isEqualTo(Status.Code.DEADLINE_EXCEEDED)));
    }

    private GeoClientImpl connect(Server geoServer, Duration timeout) {
        server = geoServer;
        var properties = new ApplicationProperties();
        var geo = properties.getGrpc().getGeoService();
        geo.setHost("localhost");
        geo.setPort(server.getPort());
        geo.setTimeout(timeout);
        client = new GeoClientImpl(properties);
        return client;
    }

    private Address address(String street) {
        return Address.create("Russia", "Moscow", street, "10", "2").getValueOrThrow();
    }
}
