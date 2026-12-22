package com.cleancode.ecommerce.user.infra.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import com.cleancode.ecommerce.customer.application.usecase.contract.CreateCustomer;
import com.cleancode.ecommerce.shared.config.security.CustomUserDetailsService;
import com.cleancode.ecommerce.shared.config.security.JwtService;
import com.cleancode.ecommerce.shared.config.security.dto.LoginRequest;

class AuthControllerTest {

	@Test
	void loginSetsHttpOnlyCookieWithoutReturningJwtInResponseBody() {
		AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
		JwtService jwtService = mock(JwtService.class);
		CustomUserDetailsService userDetailsService = mock(CustomUserDetailsService.class);
		CreateCustomer createCustomer = mock(CreateCustomer.class);
		UserDetails user = User.withUsername("customer@example.test").password("unused").roles("CUSTOMER").build();

		when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
				.thenReturn(mock(Authentication.class));
		when(userDetailsService.loadUserByUsername(user.getUsername())).thenReturn(user);
		when(jwtService.generateToken(user)).thenReturn("signed-token");

		AuthController controller = new AuthController(authenticationManager, jwtService, userDetailsService,
				createCustomer, "access_token", false, "Lax", 3_600_000);

		ResponseEntity<Void> response = controller.login(new LoginRequest(user.getUsername(), "password"));
		String cookie = response.getHeaders().getFirst(HttpHeaders.SET_COOKIE);

		assertNull(response.getBody());
		assertTrue(cookie.contains("access_token=signed-token"));
		assertTrue(cookie.contains("HttpOnly"));
		assertTrue(cookie.contains("SameSite=Lax"));
		assertTrue(cookie.contains("Path=/"));
		assertFalse(response.getHeaders().containsKey(HttpHeaders.AUTHORIZATION));
	}
}
