package gytis.courier.domain.address;

public class Address {
    private Long id;
    private Long userId;
    private AddressDetails details;

    protected Address() {}

    public Address(Long userId, AddressDetails details) {
        this.userId = userId;
        this.details = details;
    }

    public Address(Long id, Long userId, AddressDetails details) {
        this.id = id;
        this.userId = userId;
        this.details = details;
    }

    public static Address restore(Long id, AddressDetails details) {
        Address address = new Address();
        address.id = id;
        address.details = details;

        return address;
    }

    public Long getUserId() { return userId; }
    public Long getId() { return id; }
    public AddressDetails getDetails() { return details; }
    public void updateAddress(AddressDetails details) { this.details = details; }

    public void partialUpdate(String name, String street, String houseNumber, String flatNumber,
                              String city, String postCode, String phoneNumber) {

        AddressDetails newDetails = AddressDetails.createValidated(
                keepOldIfNull(name, details.getName()),
                keepOldIfNull(street, details.getStreet()),
                keepOldIfNull(houseNumber, details.getHouseNumber()),
                keepOldIfNull(flatNumber, details.getFlatNumber()),
                keepOldIfNull(city, details.getCity()),
                keepOldIfNull(postCode, details.getPostCode()),
                keepOldIfNull(phoneNumber, details.getPhoneNumber())
        );

        updateAddress(newDetails);
    }

    private <T> T keepOldIfNull(T newValue, T oldValue) {
        return newValue != null ? newValue : oldValue;
    }
}
