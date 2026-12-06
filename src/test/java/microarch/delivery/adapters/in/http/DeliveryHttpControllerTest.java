package microarch.delivery.adapters.in.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import libs.errs.GeneralErrors;
import libs.errs.Result;
import libs.errs.UnitResult;
import microarch.delivery.GlobalExceptionHandler;
import microarch.delivery.adapters.in.http.mappers.DeliveryMapperImpl;
import microarch.delivery.core.application.commands.CompleteOrderCommandHandler;
import microarch.delivery.core.application.commands.CreateCourierCommandHandler;
import microarch.delivery.core.application.commands.CreateOrderCommand;
import microarch.delivery.core.application.commands.CreateOrderCommandHandler;
import microarch.delivery.core.application.commands.MoveCourierCommandHandler;
import microarch.delivery.core.application.queries.GetAllCouriersQueryHandler;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQueryHandler;
import microarch.delivery.core.application.queries.dto.CourierDto;
import microarch.delivery.core.application.queries.dto.OrderDto;
import microarch.delivery.core.domain.model.Location;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest
@ContextConfiguration(classes = {CreateCourierController.class, CreateOrderController.class,
        CompleteOrderController.class, MoveCourierController.class, GetCouriersController.class,
        GetOrdersController.class, DeliveryMapperImpl.class, GlobalExceptionHandler.class})
class DeliveryHttpControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CreateOrderCommandHandler createOrder;

    @MockitoBean
    private CreateCourierCommandHandler createCourier;

    @MockitoBean
    private MoveCourierCommandHandler moveCourier;

    @MockitoBean
    private CompleteOrderCommandHandler completeOrder;

    @MockitoBean
    private GetAllCouriersQueryHandler getCouriers;

    @MockitoBean
    private GetNotCompletedOrdersQueryHandler getOrders;

    @Test
    void createsOrderWithZeroVolumeThroughUseCase() throws Exception {
        var orderId = UUID.randomUUID();
        when(createOrder.handle(any())).thenAnswer(invocation -> {
            CreateOrderCommand command = invocation.getArgument(0);
            assertThat(command.getVolume().getLiters()).isZero();
            return Result.success(command.getOrderId());
        });

        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": "%s",
                                  "address": {
                                    "country": "RU", "city": "Moscow", "street": "Lesnaya", "house": "1", "apartment": "2"
                                  },
                                  "volume": 0
                                }
                                """.formatted(orderId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(orderId.toString()));
    }

    @Test
    void createsCourierThroughUseCase() throws Exception {
        var courierId = UUID.randomUUID();
        when(createCourier.handle(any())).thenReturn(Result.success(courierId));

        mvc.perform(post("/api/v1/couriers").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Anna\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courierId").value(courierId.toString()));
        verify(createCourier).handle(any());
    }

    @Test
    void movesCourierToZeroCoordinateThroughUseCase() throws Exception {
        when(moveCourier.handle(any())).thenReturn(UnitResult.success());

        mvc.perform(post("/api/v1/couriers/{courierId}/move", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"x\":0,\"y\":1}"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
        verify(moveCourier).handle(any());
    }

    @Test
    void completesOrderThroughUseCase() throws Exception {
        when(completeOrder.handle(any())).thenReturn(UnitResult.success());

        mvc.perform(post("/api/v1/couriers/{courierId}/orders/{orderId}/complete", UUID.randomUUID(), UUID.randomUUID()))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
        verify(completeOrder).handle(any());
    }

    @Test
    void returnsCourierDtosFromUseCase() throws Exception {
        var courierId = UUID.randomUUID();
        when(getCouriers.handle()).thenReturn(List.of(new CourierDto(courierId, "Anna", Location.mustCreate(0, 1))));

        mvc.perform(get("/api/v1/couriers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(courierId.toString()))
                .andExpect(jsonPath("$[0].name").value("Anna"))
                .andExpect(jsonPath("$[0].location.x").value(0))
                .andExpect(jsonPath("$[0].location.y").value(1));
    }

    @Test
    void returnsActiveOrderDtosFromUseCase() throws Exception {
        var orderId = UUID.randomUUID();
        when(getOrders.handle()).thenReturn(List.of(new OrderDto(orderId, Location.mustCreate(3, 5))));

        mvc.perform(get("/api/v1/orders/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(orderId.toString()))
                .andExpect(jsonPath("$[0].location.x").value(3))
                .andExpect(jsonPath("$[0].location.y").value(5));
    }

    @Test
    void returnsConflictForUnknownCourier() throws Exception {
        var courierId = UUID.randomUUID();
        var error = GeneralErrors.notFound("courier", courierId);
        when(moveCourier.handle(any())).thenReturn(UnitResult.failure(error));

        mvc.perform(post("/api/v1/couriers/{courierId}/move", courierId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"x\":0,\"y\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value(error.getMessage()));
    }

    @Test
    void rejectsMalformedUuidBeforeUseCase() throws Exception {
        mvc.perform(post("/api/v1/couriers/{courierId}/move", "invalid-uuid")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"x\":0,\"y\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        verifyNoInteractions(moveCourier);
    }

    @Test
    void rejectsMissingOrderAddressBeforeUseCase() throws Exception {
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"%s\",\"volume\":0}".formatted(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        verifyNoInteractions(createOrder);
    }

    @Test
    void returnsGenericErrorWhenHandlerThrows() throws Exception {
        when(getOrders.handle()).thenThrow(new IllegalStateException("Internal exception details"));

        mvc.perform(get("/api/v1/orders/active"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("Внутренняя ошибка сервиса"));
    }
}
