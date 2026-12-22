package com.cleancode.ecommerce.event.customer;

public interface CustomerRegisteredEventPublisher {
	void publish(CustomerRegisteredEvent event);
}
