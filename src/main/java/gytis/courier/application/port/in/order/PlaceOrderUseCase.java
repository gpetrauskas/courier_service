package gytis.courier.application.port.in.order;

import gytis.courier.application.command.PlaceOrderCommand;

public interface PlaceOrderUseCase {
    Long placeOrder(PlaceOrderCommand command);
}
