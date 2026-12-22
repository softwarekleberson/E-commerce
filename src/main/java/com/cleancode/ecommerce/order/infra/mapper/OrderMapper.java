package com.cleancode.ecommerce.order.infra.mapper;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.cleancode.ecommerce.cart.infra.persistence.TypeCoinEntity;
import com.cleancode.ecommerce.order.domain.Order;
import com.cleancode.ecommerce.order.domain.OrderItem;
import com.cleancode.ecommerce.order.domain.state.order.OrderStatus;
import com.cleancode.ecommerce.order.domain.state.order.PendingState;
import com.cleancode.ecommerce.order.infra.persistencia.OrderEntity;
import com.cleancode.ecommerce.order.infra.persistencia.OrderItemEntity;
import com.cleancode.ecommerce.order.infra.persistencia.OrderStatusEntity;

public class OrderMapper {

	public static Order toDomain(OrderEntity entity) {
		if (entity == null) {
			return null;
		}
		
		// 1. Instancia preservando os dados originais do banco
		Order order = new Order(
			    entity.getOrder_Id(),
			    entity.getCustomer_Id(),
			    entity.getDelivery_Id(),
			    entity.getCreated_At(),
			    entity.getStatus() != null ? OrderStatus.valueOf(entity.getStatus().name()) : null,
			    new PendingState(), // Ou recrie o State com base no OrderStatus
			    entity.isDelivered()
			);
		
		// 2. Mapeia e adiciona os itens
		if (entity.getOrder_itens() != null && !entity.getOrder_itens().isEmpty()) {
			List<OrderItem> domainItems = entity.getOrder_itens().stream()
					.map(OrderItensMapper::toDomain)
					.collect(Collectors.toList());
			
			order.addOrderItem(domainItems); // Agora este método popula this.items e calcula o total!
		}
		order.restoreShippingCost(entity.getShippingCost());
		
		return order;
	}
	
	public static OrderEntity toEntity(Order order) {
		return toEntity(order, null);
	}

	public static OrderEntity toEntity(Order order, OrderEntity existingEntity) {
		if (order == null) {
			return null;
		}
		
		OrderEntity entity = existingEntity != null ? existingEntity : new OrderEntity();
		entity.setOrder_Id(order.getOrderId().getOrderId());
		entity.setCustomer_Id(order.getCustomerId().getValue());
		entity.setDelivery_Id(order.getDeliveryId());
		entity.setCreated_At(order.getCreatedAt());
		entity.setValue(order.getTotal() != null ? order.getTotal().getTotalValue() : null);
		entity.setShippingCost(order.getShippingCost());
		entity.setType_Coin(TypeCoinEntity.valueOf(order.getTotal().getTypeCoin().name()));
		entity.setStatus(OrderStatusEntity.valueOf(order.getOrderStatus().name()));
		entity.setDelivered(order.isDeliverd());
		
		Map<String, OrderItemEntity> existingItemsByReservation = entity.getOrder_itens().stream()
				.collect(Collectors.toMap(OrderItemEntity::getReservation_id, Function.identity()));
		var reservationIds = order.getItems().stream()
				.map(OrderItem::getStockOutId)
				.collect(Collectors.toCollection(HashSet::new));
		entity.getOrder_itens().removeIf(item -> !reservationIds.contains(item.getReservation_id()));

		for (OrderItem item : order.getItems()) {
			OrderItemEntity existingItem = existingItemsByReservation.get(item.getStockOutId());
			if (existingItem == null) {
				entity.getOrder_itens().add(OrderItensMapper.toEntity(item, entity));
			} else {
				OrderItensMapper.toEntity(item, entity, existingItem);
			}
		}
		
		return entity;
	}
}