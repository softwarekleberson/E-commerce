package com.cleancode.ecommerce.event.checkout;

import com.cleancode.ecommerce.order.domain.Order;
import com.cleancode.ecommerce.payment.domain.Payment;

public record CheckoutRejectedEvent(Order order, Payment payment) {
}
