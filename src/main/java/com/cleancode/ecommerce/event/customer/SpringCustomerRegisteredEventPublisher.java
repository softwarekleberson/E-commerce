package com.cleancode.ecommerce.event.customer;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class SpringCustomerRegisteredEventPublisher implements CustomerRegisteredEventPublisher {
	private final ApplicationEventPublisher applicationEventPublisher;

	public SpringCustomerRegisteredEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
		this.applicationEventPublisher = applicationEventPublisher;
	}

	@Override
	public void publish(CustomerRegisteredEvent event) {
		applicationEventPublisher.publishEvent(event);
	}
}
