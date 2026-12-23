package gytis.courier.application.command;

import gytis.courier.domain.order.OrderStatus;

public record OrderSectionUpdateCommand(
        OrderStatus status,
        String deliveryMethodName
) {
}
