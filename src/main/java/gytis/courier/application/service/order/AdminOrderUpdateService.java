package gytis.courier.application.service.order;

import gytis.courier.application.port.in.activityLog.ActivityLogUseCase;
import gytis.courier.application.port.in.order.AdminOrderUpdateUseCase;
import gytis.courier.application.port.out.DomainEventPublisher;
import gytis.courier.application.port.out.delivery.DeliveryOptionCommandPort;
import gytis.courier.application.port.out.order.OrderCommandPort;
import gytis.courier.domain.activitylog.ActivityCategory;
import gytis.courier.domain.address.AddressChange;
import gytis.courier.domain.delivery.DeliveryOption;
import gytis.courier.domain.order.Order;
import gytis.courier.application.command.OrderAddressSectionUpdateCommand;
import gytis.courier.application.command.OrderSectionUpdateCommand;
import gytis.courier.application.command.ParcelSectionUpdateCommand;
import gytis.courier.domain.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class AdminOrderUpdateService implements AdminOrderUpdateUseCase {
    private final OrderCommandPort commandPort;
    private final DeliveryOptionCommandPort deliveryPort;
    private final DomainEventPublisher eventPublisher;
    private final ActivityLogUseCase logUseCase;

    public AdminOrderUpdateService(OrderCommandPort commandPort, DeliveryOptionCommandPort deliveryPort, DomainEventPublisher eventPublisher, ActivityLogUseCase logUseCase
    ) {
        this.commandPort = commandPort;
        this.deliveryPort = deliveryPort;
        this.eventPublisher = eventPublisher;
        this.logUseCase = logUseCase;
    }

    @Override
    public void updateOrderSection(Long id, OrderSectionUpdateCommand command) {
        Order order = commandPort.getBasicById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (command.status() != null) {
            order.updateStatus(command.status());
        }

        if (command.deliveryMethodName() != null) {
            DeliveryOption newPreference = deliveryPort.findByName(command.deliveryMethodName())
                    .orElseThrow(() -> new ResourceNotFoundException("Delivery option not found"));

            order.updateDeliveryMethodPreference(newPreference);
        }

        commandPort.save(order);

        logUseCase.saveLog("ADMIN", ActivityCategory.ORDER, "order update", "Order#" + id + " updated");
    }

    @Override
    public void parcelSectionUpdate(Long id, ParcelSectionUpdateCommand command) {
        Objects.requireNonNull(command);

        Order order = commandPort.getWithParcel(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        order.updateParcelSection(command.contents(), command.status());
        commandPort.save(order);

        logUseCase.saveLog("ADMIN",ActivityCategory.ORDER,  "parcel update", "Order#" + id + " parcel data updated");
    }

    @Override
    public void orderAddressSectionUpdate(Long id, OrderAddressSectionUpdateCommand command) {
        Objects.requireNonNull(command);
        AddressChange change = command.toChanges();

        Order order = commandPort.getWithParcelAndAddresses(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));


        var maybeEvent = order.updateAddress(change, command.selectedAddress());
        maybeEvent.ifPresent(eventPublisher::publish);

        commandPort.save(order);

        logUseCase.saveLog("ADMIN", ActivityCategory.ORDER, "order address update", "Order#" + id + " address updated");
    }

    @Override
    public void markAsPaid(Long orderId) {
        Order order = commandPort.getWithParcel(orderId)
                        .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        order.markConfirmed();
        commandPort.save(order);

        logUseCase.saveLog("SYSTEM", "SYSTEM", ActivityCategory.ORDER, "pay", "Order#" + orderId + " was marked as paid by event handler");
    }

    @Override
    public void markAsCanceled(Long orderId) {
        Order order = commandPort.getWithParcel(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        order.cancel();
        commandPort.save(order);

        logUseCase.saveLog("SYSTEM", ActivityCategory.ORDER, "pay", "Order# " + orderId + " was canceled by event handler");
    }
}
