package gytis.courier.application.command;

import gytis.courier.domain.address.AddressChange;

public record OrderAddressSectionUpdateCommand(
        String selectedAddress,
        Long id,
        String city,
        String street,
        String houseNumber,
        String flatNumber,
        String phoneNumber,
        String postCode,
        String name
) {
    public AddressChange toChanges() {
        return new AddressChange(
                this.name, this.street, this.houseNumber, this.flatNumber, this.city, this.postCode, this.phoneNumber
        );
    }
}
