package com.cleancode.ecommerce.event.checkout;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.cleancode.ecommerce.cart.domain.Cart;
import com.cleancode.ecommerce.cart.domain.repository.CartRepository;
import com.cleancode.ecommerce.event.order.EventTransportPublisher;
import com.cleancode.ecommerce.event.order.OrderEvent;
import com.cleancode.ecommerce.order.domain.Order;
import com.cleancode.ecommerce.order.domain.repository.OrderRepository;
import com.cleancode.ecommerce.payment.domain.Payment;
import com.cleancode.ecommerce.payment.domain.repository.PaymentRepository;
import com.cleancode.ecommerce.stock.application.dto.StockReservationConfirmation;
import com.cleancode.ecommerce.stock.application.usecase.contract.ConfirmStockReservations;

class CheckoutEventListenersTest {

	@Test
	void approvedCheckoutTriggersItsSynchronousEffects() {
		Cart cart = mock(Cart.class);
		Order order = new Order("customer-1", "delivery-1");
		Payment payment = mock(Payment.class);
		List<StockReservationConfirmation> reservations = List.of(
				new StockReservationConfirmation("reservation-1", "product-1"));
		CheckoutApprovedEvent event = new CheckoutApprovedEvent(order, payment, cart, reservations);

		ConfirmStockReservations stockConfirmation = mock(ConfirmStockReservations.class);
		OrderRepository orderRepository = mock(OrderRepository.class);
		PaymentRepository paymentRepository = mock(PaymentRepository.class);
		CartRepository cartRepository = mock(CartRepository.class);
		EventTransportPublisher orderEventPublisher = mock(EventTransportPublisher.class);

		new CheckoutStockConfirmationListener(stockConfirmation).onCheckoutApproved(event);
		new CheckoutOrderPersistenceListener(orderRepository, orderEventPublisher).onCheckoutApproved(event);
		new CheckoutPaymentPersistenceListener(paymentRepository).onCheckoutApproved(event);
		new CheckoutCartCleanupListener(cartRepository).onCheckoutApproved(event);

		verify(stockConfirmation).execute(reservations);
		verify(orderRepository).save(order);
		verify(orderEventPublisher).publish(new OrderEvent(order.getOrderId().getOrderId()));
		verify(paymentRepository).save(payment);
		verify(cart).removeAllProducts();
		verify(cartRepository).save(cart);
	}

	@Test
	void rejectedCheckoutPersistsOrderAndPaymentWithoutPublishingOrderEvent() {
		Order order = new Order("customer-1", "delivery-1");
		Payment payment = mock(Payment.class);
		CheckoutRejectedEvent event = new CheckoutRejectedEvent(order, payment);
		OrderRepository orderRepository = mock(OrderRepository.class);
		PaymentRepository paymentRepository = mock(PaymentRepository.class);
		EventTransportPublisher orderEventPublisher = mock(EventTransportPublisher.class);

		new CheckoutOrderPersistenceListener(orderRepository, orderEventPublisher).onCheckoutRejected(event);
		new CheckoutPaymentPersistenceListener(paymentRepository).onCheckoutRejected(event);

		verify(orderRepository).save(order);
		verify(paymentRepository).save(payment);
		verifyNoInteractions(orderEventPublisher);
	}
}
