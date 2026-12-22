package com.cleancode.ecommerce.event.customer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class CustomerWelcomeEmailListener {
	private final JavaMailSender mailSender;
	private final String from;

	public CustomerWelcomeEmailListener(JavaMailSender mailSender,
			@Value("${app.mail.from:${spring.mail.username:no-reply@cleancode.com}}") String from) {
		this.mailSender = mailSender;
		this.from = from;
	}

	@Async
	@EventListener
	public void onCustomerRegistered(CustomerRegisteredEvent event) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(from);
		message.setTo(event.email());
		message.setSubject("Bem-vindo(a) à Clean Ecommerce!");
		message.setText("Olá, " + event.customerName()
				+ "!\n\nSeu cadastro foi realizado com sucesso. Seja bem-vindo(a) à Clean Ecommerce!");
		mailSender.send(message);
	}
}
