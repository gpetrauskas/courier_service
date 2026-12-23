package gytis.courier.application.port.in.order;

import gytis.courier.application.command.OrderAddressSectionUpdateCommand;
import gytis.courier.application.command.OrderSectionUpdateCommand;
import gytis.courier.application.command.ParcelSectionUpdateCommand;

public interface AdminOrderUpdateUseCase {
    void updateOrderSection(Long id, OrderSectionUpdateCommand command);
    void parcelSectionUpdate(Long id, ParcelSectionUpdateCommand command);
    void orderAddressSectionUpdate(Long id, OrderAddressSectionUpdateCommand command);
    void markAsPaid(Long orderId);
    void markAsCanceled(Long orderId);
}
