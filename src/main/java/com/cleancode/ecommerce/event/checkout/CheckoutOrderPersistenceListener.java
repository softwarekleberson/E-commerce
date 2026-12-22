package com.cleancode.ecommerce.event.checkout;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.cleancode.ecommerce.event.order.EventTransportPublisher;
import com.cleancode.ecommerce.event.order.OrderEvent;
import com.cleancode.ecommerce.order.domain.repository.OrderRepository;

@Component
public class CheckoutOrderPersistenceListener {

	private final OrderRepository orderRepository;
	private final EventTransportPublisher orderEventPublisher;

	public CheckoutOrderPersistenceListener(OrderRepository orderRepository,
			EventTransportPublisher orderEventPublisher) {
		this.orderRepository = orderRepository;
		this.orderEventPublisher = orderEventPublisher;
	}

	@EventListener
	@Order(2)
	public void onCheckoutApproved(CheckoutApprovedEvent event) {
		orderRepository.save(event.order());
		orderEventPublisher.publish(new OrderEvent(event.order().getOrderId().getOrderId()));
	}

	@EventListener
	@Order(2)
	public void onCheckoutRejected(CheckoutRejectedEvent event) {
		orderRepository.save(event.order());
	}
}
