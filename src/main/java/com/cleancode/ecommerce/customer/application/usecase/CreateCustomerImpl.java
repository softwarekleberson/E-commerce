package com.cleancode.ecommerce.customer.application.usecase;

import java.util.UUID;

import com.cleancode.ecommerce.customer.application.dtos.customer.CreateCustomerDto;
import com.cleancode.ecommerce.customer.application.dtos.customer.ListCustomerDto;
import com.cleancode.ecommerce.customer.application.usecase.contract.CreateCustomer;
import com.cleancode.ecommerce.customer.domain.contact.Contact;
import com.cleancode.ecommerce.customer.domain.contact.Phone;
import com.cleancode.ecommerce.customer.domain.customer.Birth;
import com.cleancode.ecommerce.customer.domain.customer.Customer;
import com.cleancode.ecommerce.customer.domain.customer.SystemClientStatus;
import com.cleancode.ecommerce.customer.domain.customer.repository.CustomerRepository;
import com.cleancode.ecommerce.event.customer.CustomerRegisteredEvent;
import com.cleancode.ecommerce.event.customer.CustomerRegisteredEventPublisher;
import com.cleancode.ecommerce.shared.kernel.domain.Cpf;
import com.cleancode.ecommerce.shared.kernel.domain.CustomerId;
import com.cleancode.ecommerce.shared.kernel.domain.Email;
import com.cleancode.ecommerce.shared.kernel.domain.Name;
import com.cleancode.ecommerce.shared.kernel.domain.Password;
import com.cleancode.ecommerce.shared.kernel.usecase.contract.PasswordValidationCheck;
import com.cleancode.ecommerce.shared.util.passwordencoder.contract.Passwordencoder;

public class CreateCustomerImpl implements CreateCustomer {

	private final CustomerRepository repository;
	private final PasswordValidationCheck passwordValidation;
    private final Passwordencoder encryptPassword;
	private final CustomerRegisteredEventPublisher eventPublisher;

	public CreateCustomerImpl(CustomerRepository repository, PasswordValidationCheck passwordValidation,
							  Passwordencoder encryptPassword, CustomerRegisteredEventPublisher eventPublisher) {
		this.repository = repository;
		this.passwordValidation = passwordValidation;
		this.encryptPassword = encryptPassword;
		this.eventPublisher = eventPublisher;
	}

	public ListCustomerDto execute(CreateCustomerDto dto) {
		
		passwordValidation.passwordCheckAndConfirmPassword(dto.getPassword(), dto.getConfirmPassword());
		passwordValidation.validateAcceptablePasswordFormat(dto.getPassword());
		String passwordEncode = encryptPassword.execute(dto.getPassword());
		
		Customer customer = new Customer
		(new CustomerId(UUID.randomUUID().toString()),
		 new Name(dto.getName()),
		 dto.getGender(),
		 new Birth(dto.getBirth()),
		 new Cpf(dto.getCpf()),
		 new Contact(new Phone(dto.getDdd(), dto.getPhone(), dto.getTypePhone()), new Email(dto.getEmail())),
		 new Password(passwordEncode),
		 new SystemClientStatus(true));
		
		repository.save(customer);
		eventPublisher.publish(new CustomerRegisteredEvent(
				customer.getName().getName(), customer.getEmailAuth()));
		return new ListCustomerDto(customer);
	}
}
