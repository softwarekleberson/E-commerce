package com.cleancode.ecommerce.event.checkout;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.cleancode.ecommerce.payment.domain.repository.PaymentRepository;

@Component
public class CheckoutPaymentPersistenceListener {

	private final PaymentRepository paymentRepository;

	public CheckoutPaymentPersistenceListener(PaymentRepository paymentRepository) {
		this.paymentRepository = paymentRepository;
	}

	@EventListener
	@Order(3)
	public void onCheckoutApproved(CheckoutApprovedEvent event) {
		paymentRepository.save(event.payment());
	}

	@EventListener
	@Order(3)
	public void onCheckoutRejected(CheckoutRejectedEvent event) {
		paymentRepository.save(event.payment());
	}
}
