package com.cleancode.ecommerce.event.checkout;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.cleancode.ecommerce.cart.domain.repository.CartRepository;

@Component
public class CheckoutCartCleanupListener {

	private final CartRepository cartRepository;

	public CheckoutCartCleanupListener(CartRepository cartRepository) {
		this.cartRepository = cartRepository;
	}

	@EventListener
	@Order(4)
	public void onCheckoutApproved(CheckoutApprovedEvent event) {
		event.cart().removeAllProducts();
		cartRepository.save(event.cart());
	}
}
