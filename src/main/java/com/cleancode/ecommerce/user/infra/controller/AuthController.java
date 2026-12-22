package com.cleancode.ecommerce.user.infra.controller;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cleancode.ecommerce.customer.application.dtos.customer.CreateCustomerDto;
import com.cleancode.ecommerce.customer.application.dtos.customer.ListCustomerDto;
import com.cleancode.ecommerce.customer.application.usecase.contract.CreateCustomer;
import com.cleancode.ecommerce.shared.config.security.CustomUserDetailsService;
import com.cleancode.ecommerce.shared.config.security.JwtService;
import com.cleancode.ecommerce.shared.config.security.dto.LoginRequest;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class AuthController {

	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;
	private final CustomUserDetailsService userDetailsService;
	private final CreateCustomer createCustomer;
	private final String cookieName;
	private final boolean cookieSecure;
	private final String cookieSameSite;
	private final long jwtExpirationMs;

	public AuthController(AuthenticationManager authenticationManager, JwtService jwtService,
			CustomUserDetailsService userDetailsService, CreateCustomer createCustomer,
			@Value("${app.auth.cookie-name}") String cookieName,
			@Value("${app.auth.cookie-secure}") boolean cookieSecure,
			@Value("${app.auth.cookie-same-site}") String cookieSameSite,
			@Value("${jwt.expiration-ms}") long jwtExpirationMs) {
		this.authenticationManager = authenticationManager;
		this.jwtService = jwtService;
		this.userDetailsService = userDetailsService;
		this.createCustomer = createCustomer;
		this.cookieName = cookieName;
		this.cookieSecure = cookieSecure;
		this.cookieSameSite = cookieSameSite;
		this.jwtExpirationMs = jwtExpirationMs;
	}

	
	@Operation(summary = "Authenticates a user and sets an HttpOnly JWT cookie.", security = {})
	@PostMapping("/login")
	public ResponseEntity<Void> login(@RequestBody LoginRequest request) {
		authenticationManager
				.authenticate(new UsernamePasswordAuthenticationToken(request.email(), request.password()));

		UserDetails userDetails = userDetailsService.loadUserByUsername(request.email());
		String jwtToken = jwtService.generateToken(userDetails);

		return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE, createJwtCookie(jwtToken, Duration.ofMillis(jwtExpirationMs)).toString())
				.build();
	}

	@GetMapping("/csrf")
	@Operation(summary = "Returns a CSRF token for browser requests.", security = {})
	public CsrfToken csrf(CsrfToken csrfToken) {
		return csrfToken;
	}

	@PostMapping("/logout")
	@Operation(summary = "Clears the authentication cookie.", security = {})
	public ResponseEntity<Void> logout() {
		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE, createJwtCookie("", Duration.ZERO).toString())
				.build();
	}

    @Operation(
    		summary = "Create new Customer.",
    		security = {}
    ) 
	@PostMapping("/customer")
	public ResponseEntity<ListCustomerDto> createCustomer(@Valid @RequestBody CreateCustomerDto dto) {
		var created = createCustomer.execute(dto);
		return ResponseEntity.status(HttpStatus.CREATED).body(created);
	}

	private ResponseCookie createJwtCookie(String token, Duration maxAge) {
		return ResponseCookie.from(cookieName, token)
				.httpOnly(true)
				.secure(cookieSecure)
				.sameSite(cookieSameSite)
				.path("/")
				.maxAge(maxAge)
				.build();
	}
}