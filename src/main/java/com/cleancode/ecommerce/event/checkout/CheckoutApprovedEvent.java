package com.cleancode.ecommerce.event.checkout;

import java.util.List;

import com.cleancode.ecommerce.cart.domain.Cart;
import com.cleancode.ecommerce.order.domain.Order;
import com.cleancode.ecommerce.payment.domain.Payment;
import com.cleancode.ecommerce.stock.application.dto.StockReservationConfirmation;

public record CheckoutApprovedEvent(Order order, Payment payment, Cart cart,
		List<StockReservationConfirmation> stockReservations) {
}
