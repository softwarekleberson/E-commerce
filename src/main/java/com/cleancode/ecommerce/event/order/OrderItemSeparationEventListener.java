package com.cleancode.ecommerce.event.order;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.cleancode.ecommerce.order.application.usecase.item.contract.SeparationOrder;

@Component
public class OrderItemSeparationEventListener {

	private final SeparationOrder separationOrder;

	public OrderItemSeparationEventListener(SeparationOrder separationOrder) {
		this.separationOrder = separationOrder;
	}
	
	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onSeparationItem (OrderEvent event) {
		separationOrder.execute(event.orderId());
	}
}