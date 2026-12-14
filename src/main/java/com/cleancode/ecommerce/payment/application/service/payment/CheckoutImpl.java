package com.cleancode.ecommerce.payment.application.service.payment;

import java.math.BigDecimal;
import org.springframework.transaction.annotation.Transactional;

import com.cleancode.ecommerce.cart.domain.Cart;
import com.cleancode.ecommerce.cart.domain.repository.CartRepository;
import com.cleancode.ecommerce.customer.domain.address.Delivery;
import com.cleancode.ecommerce.customer.domain.customer.Customer;
import com.cleancode.ecommerce.customer.domain.customer.repository.CustomerRepository;
import com.cleancode.ecommerce.event.order.EventTransportPublisher;
import com.cleancode.ecommerce.event.order.OrderEvent;
import com.cleancode.ecommerce.order.domain.Order;
import com.cleancode.ecommerce.order.domain.repository.OrderRepository;
import com.cleancode.ecommerce.order.domain.shipping.ShippingCostStrategyFactory;
import com.cleancode.ecommerce.payment.application.dto.PaymentDetails;
import com.cleancode.ecommerce.payment.application.dto.PaymentExecutionResult;
import com.cleancode.ecommerce.payment.application.service.payment.contract.Checkout;
import com.cleancode.ecommerce.payment.application.service.payment.contract.PaymentMethodFactory;
import com.cleancode.ecommerce.payment.application.usecase.contract.PaymentMethod;
import com.cleancode.ecommerce.payment.domain.Payment;
import com.cleancode.ecommerce.payment.domain.exceptions.IllegalDomainPayment;
import com.cleancode.ecommerce.payment.domain.repository.PaymentRepository;
import com.cleancode.ecommerce.shared.kernel.domain.Total;
import com.cleancode.ecommerce.shared.kernel.exception.CustomerNotActivedExcepetion;
import com.cleancode.ecommerce.stock.application.dto.StockReservationConfirmation;
import com.cleancode.ecommerce.stock.application.usecase.contract.ConfirmStockReservations;

public class CheckoutImpl implements Checkout {

	private final CustomerRepository customerRepository;
	private final CartRepository cartRepository;
	private final ConfirmStockReservations confirmStockReservations;
	private final PaymentRepository paymentRepository;
	private final OrderRepository orderRepository;
	private final PaymentMethodFactory paymentMethodFactory;
	private final EventTransportPublisher eventTransportPublisher;
	private final ShippingCostStrategyFactory shippingStrategyFactory;


	public CheckoutImpl(CustomerRepository customerRepository, CartRepository cartRepository,
			ConfirmStockReservations confirmStockReservations, PaymentRepository paymentRepository, OrderRepository orderRepository,
			PaymentMethodFactory paymentMethodFactory, EventTransportPublisher eventTransportPublisher) {
		this(customerRepository, cartRepository, confirmStockReservations, paymentRepository, orderRepository, paymentMethodFactory,
				eventTransportPublisher, new ShippingCostStrategyFactory(java.util.List.of(
						new com.cleancode.ecommerce.order.domain.shipping.FreeShippingStrategy(),
						new com.cleancode.ecommerce.order.domain.shipping.StandardShippingStrategy(),
						new com.cleancode.ecommerce.order.domain.shipping.ExpensiveShippingStrategy())));
	}

	public CheckoutImpl(CustomerRepository customerRepository, CartRepository cartRepository,
			ConfirmStockReservations confirmStockReservations, PaymentRepository paymentRepository, OrderRepository orderRepository,
			PaymentMethodFactory paymentMethodFactory, EventTransportPublisher eventTransportPublisher,
			ShippingCostStrategyFactory shippingStrategyFactory) {

		this.customerRepository = customerRepository;
		this.cartRepository = cartRepository;
		this.confirmStockReservations = confirmStockReservations;
		this.paymentRepository = paymentRepository;
		this.orderRepository = orderRepository;
		this.paymentMethodFactory = paymentMethodFactory;
		this.eventTransportPublisher = eventTransportPublisher;
		this.shippingStrategyFactory = shippingStrategyFactory;
	}

	@Override
	@Transactional(noRollbackFor = IllegalDomainPayment.class)
	public void execute(String email, PaymentDetails dto) {

		// 1️⃣ Buscar cliente e carrinho
		Customer customer = getCustomer(email);
		customerIsActive(email);
		
		Cart cart = getCart(customer);
		if (cart.getCartItens() == null || cart.getCartItens().isEmpty()) {
			throw new IllegalDomainPayment("Cannot process payment with an empty cart");
		}

		// Encontra o endereço de entrega principal
		Delivery delivery = customer.findMainDelivery();
		String deliveryPublicId = delivery.getPublicId();
		
		
		// 2️⃣ Criar pedido e adicionar itens
		Order order = new Order(customer.getId().getValue(), deliveryPublicId, shippingStrategyFactory);
		cart.getCartItens().forEach(item -> order.addItem(item.getProductName().getName(), item.getProductId().getProductId(),
				item.getUnitPrice().getPrice(), item.getQuantity().getQuantity(), item.getReservationId()));

		// 3️⃣ Criar pagamento usando o total calculado pelo pedido
		Total orderTotal = order.calculateTotal();

		if (orderTotal.getTotalValue().compareTo(BigDecimal.ZERO) <= 0) {
			throw new IllegalDomainPayment("Order total must be greater than zero");
		}

		Payment payment = new Payment(customer.getId().getValue(), orderTotal, order.getOrderId().getOrderId());

		// 4️⃣ Adicionar descrição do pagamento (cartão, voucher)
		addDescriptionPayment(dto, payment);

		// 5️⃣ Processar pagamento via strategy
		PaymentMethod strategy = paymentMethodFactory.create(dto);
		PaymentExecutionResult result = payment.process(strategy, dto);

		// 6️⃣ Validar sucesso do pagamento
		if (!result.success()) {
			orderRepository.save(order);
			payment.rejectedPayment();
			paymentRepository.save(payment);
			throw new IllegalDomainPayment("Payment failed: " + result.errorMessage());
		}

		// 7️⃣ Marcar pedido como pago
		order.pay();
		payment.approvetPayment();

		// 8️⃣ Confirmar estoque
		confirmStockReservations.execute(cart.getCartItens().stream()
				.map(item -> new StockReservationConfirmation(item.getReservationId(), item.getProductId().getProductId()))
				.toList());

		// 9️⃣ Persistir pedido e pagamento
		orderRepository.save(order);
		paymentRepository.save(payment);
		
		// 🔟 Limpar carrinho
		cart.removeAllProducts();
		cartRepository.save(cart);
		
		// Evento para atualizar todos os itens do pedido de eperando pagamento para em separação
		eventTransportPublisher.publish(new OrderEvent(order.getOrderId().getOrderId()));

	}

	private void addDescriptionPayment(PaymentDetails dto, Payment payment) {
		if (dto.numberCardOne() != null && dto.amountCardOne().compareTo(BigDecimal.ZERO) > 0) {
			payment.addDescriptionPayment(dto.typePayment());
		}
		if (dto.voucherId() != null) {
			payment.addDescriptionPayment(dto.typePayment());
		}
	}

	private Cart getCart(Customer customer) {
		return cartRepository.getCartCustomerForUpdate(customer.getId().getValue())
				.orElseThrow(() -> new IllegalDomainPayment("Cart not found for customer"));
	}

	private Customer getCustomer(String email) {
		return customerRepository.findByEmail(email)
				.orElseThrow(() -> new IllegalDomainPayment("Customer not found with email: " + email));
	}
	
	private void customerIsActive(String email) {
		Customer customer = customerRepository.findByEmail(email)
		.orElseThrow(() -> new IllegalDomainPayment("Customer not found with email: " + email));
		
		if(!customer.getSystemClientStatus()) {
			throw new CustomerNotActivedExcepetion("Customer need actived to buy");
		}
	}
}
