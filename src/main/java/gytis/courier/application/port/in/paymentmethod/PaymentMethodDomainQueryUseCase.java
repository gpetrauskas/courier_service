package gytis.courier.application.port.in.paymentmethod;

import gytis.courier.domain.payment.method.PaymentMethod;

public interface PaymentMethodDomainQueryUseCase {
    PaymentMethod findByIdAndUserId(Long methodId, Long userid);
}
