package com.cleancode.ecommerce.payment.application.service.payment;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.cleancode.ecommerce.cart.domain.Cart;
import com.cleancode.ecommerce.cart.domain.CartItem;
import com.cleancode.ecommerce.cart.domain.repository.CartRepository;
import com.cleancode.ecommerce.customer.domain.address.Delivery;
import com.cleancode.ecommerce.customer.domain.customer.Customer;
import com.cleancode.ecommerce.customer.domain.customer.repository.CustomerRepository;
import com.cleancode.ecommerce.event.checkout.CheckoutApprovedEvent;
import com.cleancode.ecommerce.event.checkout.CheckoutEventPublisher;
import com.cleancode.ecommerce.event.checkout.CheckoutRejectedEvent;
import com.cleancode.ecommerce.payment.application.dto.PaymentDetails;
import com.cleancode.ecommerce.payment.application.dto.PaymentExecutionResult;
import com.cleancode.ecommerce.payment.application.service.payment.contract.PaymentMethodFactory;
import com.cleancode.ecommerce.payment.application.usecase.contract.PaymentMethod;
import com.cleancode.ecommerce.payment.domain.TypePayment;
import com.cleancode.ecommerce.payment.domain.exceptions.IllegalDomainPayment;
import com.cleancode.ecommerce.shared.kernel.domain.CustomerId;
import com.cleancode.ecommerce.shared.kernel.domain.Name;
import com.cleancode.ecommerce.shared.kernel.domain.Price;
import com.cleancode.ecommerce.shared.kernel.domain.ProductId;
import com.cleancode.ecommerce.shared.kernel.domain.Quantity;
import com.cleancode.ecommerce.shared.kernel.domain.TypeCoin;
import com.cleancode.ecommerce.stock.application.dto.StockReservationConfirmation;

class CheckoutImplTest {

	private static final String CUSTOMER_EMAIL = "customer@example.test";
	private static final String CUSTOMER_ID = "customer-1";
	private static final BigDecimal PAYMENT_AMOUNT = new BigDecimal("120.00");

	private CustomerRepository customerRepository;
	private CartRepository cartRepository;
	private PaymentMethodFactory paymentMethodFactory;
	private PaymentMethod paymentMethod;
	private CheckoutEventPublisher checkoutEventPublisher;
	private CheckoutImpl checkout;
	private Cart cart;
	private PaymentDetails paymentDetails;

	@BeforeEach
	void setUp() {
		customerRepository = mock(CustomerRepository.class);
		cartRepository = mock(CartRepository.class);
		paymentMethodFactory = mock(PaymentMethodFactory.class);
		paymentMethod = mock(PaymentMethod.class);
		checkoutEventPublisher = mock(CheckoutEventPublisher.class);
		checkout = new CheckoutImpl(customerRepository, cartRepository, paymentMethodFactory, checkoutEventPublisher);

		Customer customer = mock(Customer.class);
		when(customer.getId()).thenReturn(new CustomerId(CUSTOMER_ID));
		when(customer.getSystemClientStatus()).thenReturn(true);
		Delivery delivery = mock(Delivery.class);
		when(delivery.getPublicId()).thenReturn("delivery-1");
		when(customer.findMainDelivery()).thenReturn(delivery);
		when(customerRepository.findByEmail(CUSTOMER_EMAIL)).thenReturn(Optional.of(customer));

		cart = mock(Cart.class);
		when(cartRepository.getCartCustomerForUpdate(CUSTOMER_ID)).thenReturn(Optional.of(cart));
		List<CartItem> cartItems = List.of(cartItem("product-1", "reservation-1"),
				cartItem("product-2", "reservation-2"));
		when(cart.getCartItens()).thenReturn(cartItems);

		paymentDetails = new PaymentDetails(TypePayment.CARD, "card-number", PAYMENT_AMOUNT, null, null, null);
		when(paymentMethodFactory.create(paymentDetails)).thenReturn(paymentMethod);
		when(paymentMethod.payment(PAYMENT_AMOUNT, paymentDetails))
				.thenReturn(new PaymentExecutionResult(true, "test-provider", null));
	}

	@Test
	void checkoutPublishesApprovalWithAllCartReservations() {
		checkout.execute(CUSTOMER_EMAIL, paymentDetails);

		verify(checkoutEventPublisher).publish(argThat((CheckoutApprovedEvent event) ->
				event.stockReservations().equals(List.of(
						new StockReservationConfirmation("reservation-1", "product-1"),
						new StockReservationConfirmation("reservation-2", "product-2")))
						&& event.cart() == cart));
		verify(cartRepository).getCartCustomerForUpdate(CUSTOMER_ID);
	}

	@Test
	void eventHandlerFailurePropagatesFromCheckoutPublication() {
		doThrow(new IllegalDomainPayment("Stock confirmation failed"))
				.when(checkoutEventPublisher).publish(org.mockito.ArgumentMatchers.any(CheckoutApprovedEvent.class));

		assertThrows(IllegalDomainPayment.class, () -> checkout.execute(CUSTOMER_EMAIL, paymentDetails));

		verify(cartRepository, never()).save(cart);
	}

	@Test
	void checkoutRejectsPaymentWhenCartIsEmpty() {
		when(cart.getCartItens()).thenReturn(List.of());

		assertThrows(IllegalDomainPayment.class, () -> checkout.execute(CUSTOMER_EMAIL, paymentDetails));

		verify(paymentMethodFactory, never()).create(paymentDetails);
		verify(checkoutEventPublisher, never()).publish(org.mockito.ArgumentMatchers.any(CheckoutApprovedEvent.class));
		verify(checkoutEventPublisher, never()).publish(org.mockito.ArgumentMatchers.any(CheckoutRejectedEvent.class));
	}

	@Test
	void rejectedPaymentPublishesEventBeforeRaisingPaymentFailure() {
		when(paymentMethod.payment(PAYMENT_AMOUNT, paymentDetails))
				.thenReturn(new PaymentExecutionResult(false, "test-provider", "declined"));

		assertThrows(IllegalDomainPayment.class, () -> checkout.execute(CUSTOMER_EMAIL, paymentDetails));

		verify(checkoutEventPublisher).publish(org.mockito.ArgumentMatchers.any(CheckoutRejectedEvent.class));
		verify(checkoutEventPublisher, never()).publish(org.mockito.ArgumentMatchers.any(CheckoutApprovedEvent.class));
	}

	private CartItem cartItem(String productId, String reservationId) {
		CartItem item = mock(CartItem.class);
		when(item.getProductName()).thenReturn(new Name("Product " + productId));
		when(item.getProductId()).thenReturn(new ProductId(productId));
		when(item.getUnitPrice()).thenReturn(new Price(new BigDecimal("60.00"), TypeCoin.DOLAR));
		when(item.getQuantity()).thenReturn(new Quantity(1));
		when(item.getReservationId()).thenReturn(reservationId);
		return item;
	}
}
