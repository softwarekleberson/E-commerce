package com.cleancode.ecommerce.event.checkout;

public interface CheckoutEventPublisher {

	void publish(CheckoutApprovedEvent event);

	void publish(CheckoutRejectedEvent event);
}
