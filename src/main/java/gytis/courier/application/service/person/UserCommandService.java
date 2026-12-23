package gytis.courier.application.service.person;

import gytis.courier.application.command.UserSelfEditCommand;
import gytis.courier.application.port.in.paymentmethod.DeletePaymentMethodUseCase;
import gytis.courier.application.port.in.paymentmethod.PaymentMethodDomainQueryUseCase;
import gytis.courier.application.port.in.person.EditMyInfoUseCase;
import gytis.courier.application.port.in.person.SaveNewPaymentMethodUseCase;
import gytis.courier.application.port.out.address.AddressPersistencePort;
import gytis.courier.application.port.out.person.UserCommandPort;
import gytis.courier.domain.payment.method.PaymentMethod;
import gytis.courier.domain.person.User;
import gytis.courier.domain.exception.ResourceNotFoundException;
import gytis.courier.exception.UnauthorizedAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserCommandService implements DeletePaymentMethodUseCase, EditMyInfoUseCase, SaveNewPaymentMethodUseCase, PaymentMethodDomainQueryUseCase {
    private final UserCommandPort userPort;
    private final AddressPersistencePort addressPort;

    public UserCommandService(UserCommandPort userPort, AddressPersistencePort addressPort) {
        this.userPort = userPort;
        this.addressPort = addressPort;
    }

    @Override
    public void editMyInfo(UserSelfEditCommand command) {
        User me = userPort.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (command.defaultAddressId() != null) {
            if (!addressPort.addressIdOwnedByUserId(command.defaultAddressId(), command.userId())) {
                throw new UnauthorizedAccessException("Invalid address id");
            }
        }

        me.selfUpdate(command.phoneNumber(), command.defaultAddressId(), command.subscribed());
        userPort.save(me);
    }

    @Override
    public void delete(Long methodId, Long userId) {
        User user = findUserWithPaymentMethods(userId);

        user.removePaymentMethod(methodId);
        userPort.deletePaymentMethod(methodId, userId);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void save(Long userId, PaymentMethod method, String token) {
        User user = findUserWithPaymentMethods(userId);

        user.maybeSaveMethod(method, token);

        userPort.saveWithPaymentMethods(user);
    }

    @Override
    public PaymentMethod findByIdAndUserId(Long methodId, Long userId) {
        User user = findUserWithPaymentMethods(userId);

        return user.getMethodById(methodId);
    }

    private User findUserWithPaymentMethods(Long userId) {
        return userPort.findWithPaymentMethodsById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
