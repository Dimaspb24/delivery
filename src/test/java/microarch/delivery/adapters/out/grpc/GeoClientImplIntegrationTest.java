package microarch.delivery.adapters.out.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeout;

import clients.geo.GeoGrpc;
import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import java.io.IOException;
import java.time.Duration;
import microarch.delivery.ApplicationProperties;
import microarch.delivery.core.domain.model.Address;
import microarch.delivery.core.domain.model.Location;
import microarch.delivery.core.ports.GeoClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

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

    @ParameterizedTest
    @CsvSource({"Серверная,6,6", "Zero location,0,0"})
    void requestsLocationByStreetAndAcceptsZeroCoordinates(String street, int x, int y) throws IOException {
        var adapter = connect(new GeoStubConfiguration().geoStubServer(), Duration.ofSeconds(2));

        assertThat(adapter.getLocation(address(street)).getValueOrThrow()).isEqualTo(Location.mustCreate(x, y));
    }

    @ParameterizedTest
    @ValueSource(strings = {GeoStubConfiguration.MISSING_LOCATION_STREET, GeoStubConfiguration.INVALID_LOCATION_STREET})
    void rejectsMissingOrInvalidLocation(String street) throws IOException {
        var adapter = connect(new GeoStubConfiguration().geoStubServer(), Duration.ofSeconds(2));

        assertThat(adapter.getLocation(address(street)).getError()).isEqualTo(GeoClient.Errors.invalidResponse());
    }

    @Test
    void mapsGrpcFailureToGeoUnavailable() throws IOException {
        var adapter = connect(new GeoStubConfiguration().geoStubServer(), Duration.ofSeconds(2));

        assertThat(adapter.getLocation(address(GeoStubConfiguration.UNAVAILABLE_STREET)).getError())
                .isEqualTo(GeoClient.Errors.unavailable());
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

        var result = assertTimeout(Duration.ofSeconds(1),
                () -> adapter.getLocation(address(GeoStubConfiguration.KNOWN_STREET)));

        assertThat(result.getError()).isEqualTo(GeoClient.Errors.unavailable());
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
