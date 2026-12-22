package com.cleancode.ecommerce.shared.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import com.cleancode.ecommerce.shared.config.security.JwtAuthFilter;
import com.cleancode.ecommerce.shared.config.security.JwtService;

import jakarta.servlet.http.Cookie;

class JwtAuthFilterTest {

	private JwtService jwtService;
	private UserDetailsService userDetailsService;
	private JwtAuthFilter filter;

	@BeforeEach
	void setUp() {
		jwtService = org.mockito.Mockito.mock(JwtService.class);
		userDetailsService = org.mockito.Mockito.mock(UserDetailsService.class);
		filter = new JwtAuthFilter(jwtService, userDetailsService, "access_token");
		SecurityContextHolder.clearContext();
	}

	@AfterEach
	void clearSecurityContext() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void authenticatesUsingJwtCookie() throws Exception {
		String token = "signed-token";
		String email = "customer@example.test";
		UserDetails user = User.withUsername(email).password("unused").roles("CUSTOMER").build();
		when(jwtService.extractUsername(token)).thenReturn(email);
		when(userDetailsService.loadUserByUsername(email)).thenReturn(user);
		when(jwtService.isTokenValid(token, user)).thenReturn(true);

		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/customer/orders");
		request.setServletPath("/customer/orders");
		request.setCookies(new Cookie("access_token", token));
		filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

		assertNotNull(SecurityContextHolder.getContext().getAuthentication());
		assertEquals(email, SecurityContextHolder.getContext().getAuthentication().getName());
	}

	@Test
	void ignoresBearerTokenOutsideActuatorRoutes() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/customer/orders");
		request.setServletPath("/customer/orders");
		request.addHeader("Authorization", "Bearer signed-token");

		filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

		assertNull(SecurityContextHolder.getContext().getAuthentication());
		verify(jwtService, never()).extractUsername("signed-token");
	}

	@Test
	void continuesToAcceptBearerTokenForActuatorScraping() throws Exception {
		String token = "prometheus-token";
		String email = "admin@example.test";
		UserDetails admin = User.withUsername(email).password("unused").roles("ADM").build();
		when(jwtService.extractUsername(token)).thenReturn(email);
		when(userDetailsService.loadUserByUsername(email)).thenReturn(admin);
		when(jwtService.isTokenValid(token, admin)).thenReturn(true);

		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/prometheus");
		request.setServletPath("/actuator/prometheus");
		request.addHeader("Authorization", "Bearer " + token);
		filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

		assertEquals(email, SecurityContextHolder.getContext().getAuthentication().getName());
		verify(jwtService).extractUsername(token);
	}
}
