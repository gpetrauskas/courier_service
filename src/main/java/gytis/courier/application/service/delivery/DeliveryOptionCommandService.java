package gytis.courier.application.service.delivery;

import gytis.courier.application.port.in.activityLog.ActivityLogUseCase;
import gytis.courier.application.port.in.delivery.AddDeliveryOptionUseCase;
import gytis.courier.application.port.in.delivery.DeleteDeliveryOptionUseCase;
import gytis.courier.application.port.in.delivery.UpdateDeliveryOptionUseCase;
import gytis.courier.application.port.out.delivery.DeliveryOptionCommandPort;
import gytis.courier.domain.activitylog.ActivityCategory;
import gytis.courier.domain.delivery.DeliveryOption;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class DeliveryOptionCommandService implements AddDeliveryOptionUseCase, UpdateDeliveryOptionUseCase, DeleteDeliveryOptionUseCase {
    private final DeliveryOptionCommandPort port;
    private final ActivityLogUseCase logUseCase;

    public DeliveryOptionCommandService(DeliveryOptionCommandPort port, ActivityLogUseCase logUseCase) {
        this.port = port;
        this.logUseCase = logUseCase;
    }

    @Override
    public void updateDeliveryMethod(UpdateDeliveryOptionCommand command) {
        Objects.requireNonNull(command);
        DeliveryOption old = port.findById(command.id());
        DeliveryOption updated = old.update(command.name(), command.description(), command.price());

        if (old == updated) {
            throw new IllegalArgumentException("Nothing was updated");
        }

        port.save(updated);

        logUseCase.saveLog("ADMIN", ActivityCategory.SETTINGS, "option update", "#" + updated.id() + " option updated");
    }

    @Override
    public void add(CreateDeliveryOptionCommand command) {
        Objects.requireNonNull(command);

        DeliveryOption newOption = DeliveryOption.create(command.name(), command.description(), command.price(), command.disabled());
        port.create(newOption);

        logUseCase.saveLog("ADMIN", ActivityCategory.SETTINGS, "option added", newOption.name() + " option added");
    }

    @Override
    public void delete(Long id) {
        port.delete(id);
        logUseCase.saveLog("ADMIN", ActivityCategory.SETTINGS, "option delete", "#" + id + " option deleted");
    }
}
