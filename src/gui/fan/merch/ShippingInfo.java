package gui.fan.merch;

/** What the fan typed on the Shipping Information screen, carried to the payment screen (and back again). */
class ShippingInfo {
    final String fullName;
    final String phone;     // normalized, e.g. +639171234567
    final String address;
    final String city;
    final String province;

    ShippingInfo(String fullName, String phone, String address, String city, String province) {
        this.fullName = fullName;
        this.phone = phone;
        this.address = address;
        this.city = city;
        this.province = province;
    }
}