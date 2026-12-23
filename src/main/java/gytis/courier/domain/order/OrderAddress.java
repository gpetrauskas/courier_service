package gytis.courier.domain.order;

import gytis.courier.domain.address.AddressChange;
import gytis.courier.domain.address.AddressDetails;

public class OrderAddress {
    private AddressDetails details;

    protected OrderAddress() {}
    public OrderAddress(AddressDetails details) {
        this.details = details;
    }

    public AddressDetails getDetails() { return details; }

    public void update(AddressChange change) {
        this.details = AddressDetails.createValidated(
                (change.name() != null) ? change.name() : this.details.getName(),
                (change.street() != null) ? change.street() : this.details.getStreet(),
                (change.houseNumber() != null) ? change.houseNumber() : this.details.getHouseNumber(),
                (change.flatNumber() != null) ? change.flatNumber() : this.details.getFlatNumber(),
                (change.city() != null) ? change.city() : this.details.getCity(),
                (change.postCode() != null) ? change.postCode() : this.details.getPostCode(),
                (change.phoneNumber() != null) ? change.phoneNumber() : this.details.getPhoneNumber()
        );
    }

    public static OrderAddress from(AddressDetails addressDetails) {
        return new OrderAddress(addressDetails);
    }
}