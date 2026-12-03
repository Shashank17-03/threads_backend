package com.threads.backend.event;

public class CustomerRegisteredEvent {

    private final String customerEmail;
    private final String customerName;

    public CustomerRegisteredEvent(String customerEmail, String customerName) {
        this.customerEmail = customerEmail;
        this.customerName = customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public String getCustomerName() {
        return customerName;
    }
}
