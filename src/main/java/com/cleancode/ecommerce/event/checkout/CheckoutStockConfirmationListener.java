package com.cleancode.ecommerce.event.checkout;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.cleancode.ecommerce.stock.application.usecase.contract.ConfirmStockReservations;

@Component
public class CheckoutStockConfirmationListener {

	private final ConfirmStockReservations confirmStockReservations;

	public CheckoutStockConfirmationListener(ConfirmStockReservations confirmStockReservations) {
		this.confirmStockReservations = confirmStockReservations;
	}

	@EventListener
	@Order(1)
	public void onCheckoutApproved(CheckoutApprovedEvent event) {
		confirmStockReservations.execute(event.stockReservations());
	}
}
