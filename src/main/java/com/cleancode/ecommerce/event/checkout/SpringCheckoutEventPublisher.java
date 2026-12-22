package com.cleancode.ecommerce.event.checkout;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class SpringCheckoutEventPublisher implements CheckoutEventPublisher {

	private final ApplicationEventPublisher applicationEventPublisher;

	public SpringCheckoutEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
		this.applicationEventPublisher = applicationEventPublisher;
	}

	@Override
	public void publish(CheckoutApprovedEvent event) {
		applicationEventPublisher.publishEvent(event);
	}

	@Override
	public void publish(CheckoutRejectedEvent event) {
		applicationEventPublisher.publishEvent(event);
	}
}
