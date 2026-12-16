package com.cleancode.ecommerce.payment.application.service.payment;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

import com.cleancode.ecommerce.cart.domain.Cart;
import com.cleancode.ecommerce.cart.domain.repository.CartRepository;
import com.cleancode.ecommerce.customer.domain.address.Delivery;
import com.cleancode.ecommerce.customer.domain.customer.Customer;
import com.cleancode.ecommerce.customer.domain.customer.repository.CustomerRepository;
import com.cleancode.ecommerce.event.checkout.CheckoutApprovedEvent;
import com.cleancode.ecommerce.event.checkout.CheckoutEventPublisher;
import com.cleancode.ecommerce.event.checkout.CheckoutRejectedEvent;
import com.cleancode.ecommerce.order.domain.Order;
import com.cleancode.ecommerce.order.domain.shipping.ShippingCostStrategyFactory;
import com.cleancode.ecommerce.payment.application.dto.PaymentDetails;
import com.cleancode.ecommerce.payment.application.dto.PaymentExecutionResult;
import com.cleancode.ecommerce.payment.application.service.payment.contract.Checkout;
import com.cleancode.ecommerce.payment.application.service.payment.contract.PaymentMethodFactory;
import com.cleancode.ecommerce.payment.application.usecase.contract.PaymentMethod;
import com.cleancode.ecommerce.payment.domain.Payment;
import com.cleancode.ecommerce.payment.domain.exceptions.IllegalDomainPayment;
import com.cleancode.ecommerce.shared.kernel.domain.Total;
import com.cleancode.ecommerce.shared.kernel.exception.CustomerNotActivedExcepetion;
import com.cleancode.ecommerce.stock.application.dto.StockReservationConfirmation;

public class CheckoutImpl implements Checkout {

	private final CustomerRepository customerRepository;
	private final CartRepository cartRepository;
	private final PaymentMethodFactory paymentMethodFactory;
	private final CheckoutEventPublisher checkoutEventPublisher;
	private final ShippingCostStrategyFactory shippingStrategyFactory;


	public CheckoutImpl(CustomerRepository customerRepository, CartRepository cartRepository,
			PaymentMethodFactory paymentMethodFactory, CheckoutEventPublisher checkoutEventPublisher) {
		this(customerRepository, cartRepository, paymentMethodFactory, checkoutEventPublisher,
				new ShippingCostStrategyFactory(java.util.List.of(
						new com.cleancode.ecommerce.order.domain.shipping.FreeShippingStrategy(),
						new com.cleancode.ecommerce.order.domain.shipping.StandardShippingStrategy(),
						new com.cleancode.ecommerce.order.domain.shipping.ExpensiveShippingStrategy())));
	}

	public CheckoutImpl(CustomerRepository customerRepository, CartRepository cartRepository,
			PaymentMethodFactory paymentMethodFactory, CheckoutEventPublisher checkoutEventPublisher,
			ShippingCostStrategyFactory shippingStrategyFactory) {

		this.customerRepository = customerRepository;
		this.cartRepository = cartRepository;
		this.paymentMethodFactory = paymentMethodFactory;
		this.checkoutEventPublisher = checkoutEventPublisher;
		this.shippingStrategyFactory = shippingStrategyFactory;
	}

	@Override
	@Transactional(noRollbackFor = IllegalDomainPayment.class)
	public void execute(String email, PaymentDetails dto) {

		// 1️⃣ Buscar cliente e carrinho
		Customer customer = getCustomer(email);
		customerIsActive(customer);
		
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
			payment.rejectedPayment();
			checkoutEventPublisher.publish(new CheckoutRejectedEvent(order, payment));
			throw new IllegalDomainPayment("Payment failed: " + result.errorMessage());
		}

		// 7️⃣ Marcar pedido como pago
		order.pay();
		payment.approvetPayment();

		List<StockReservationConfirmation> stockReservations = cart.getCartItens().stream()
				.map(item -> new StockReservationConfirmation(item.getReservationId(), item.getProductId().getProductId()))
				.toList();
		checkoutEventPublisher.publish(new CheckoutApprovedEvent(order, payment, cart, stockReservations));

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
	
	private void customerIsActive(Customer customer) {
		if(!customer.getSystemClientStatus()) {
			throw new CustomerNotActivedExcepetion("Customer need actived to buy");
		}
	}
}
