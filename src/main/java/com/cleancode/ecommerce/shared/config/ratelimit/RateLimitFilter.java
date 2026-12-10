package com.cleancode.ecommerce.shared.config.ratelimit;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class RateLimitFilter extends OncePerRequestFilter {
	private static final Logger logger = LoggerFactory.getLogger(RateLimitFilter.class);

	private final RateLimitProperties properties;
	private final RedisRateLimiter rateLimiter;

	public RateLimitFilter(RateLimitProperties properties, RedisRateLimiter rateLimiter) {
		this.properties = properties;
		this.rateLimiter = rateLimiter;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		if (!properties.enabled()) {
			filterChain.doFilter(request, response);
			return;
		}

		RateLimitRoute route = findRoute(request.getMethod(), request.getServletPath());
		if (route == null) {
			filterChain.doFilter(request, response);
			return;
		}

		RateLimitProperties.Policy policy = properties.policies().get(route.policyName());
		if (policy == null) {
			throw new IllegalStateException("Missing rate-limit policy: " + route.policyName());
		}

		String identity = route.userScoped() ? authenticatedUserOrIp(request) : request.getRemoteAddr();
		String redisKey = "ecommerce:rate-limit:" + route.policyName() + ":" + hash(identity);
		final long retryAfter;
		try {
			retryAfter = rateLimiter.tryAcquire(redisKey, policy);
		} catch (DataAccessException exception) {
			logger.error("Redis unavailable while enforcing rate limits for {}", route.policyName(), exception);
			writeError(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Rate limit service unavailable");
			return;
		}

		if (retryAfter > 0) {
			response.setHeader("Retry-After", Long.toString(retryAfter));
			writeError(response, HttpStatus.TOO_MANY_REQUESTS.value(), "Rate limit exceeded");
			return;
		}

		filterChain.doFilter(request, response);
	}

	private RateLimitRoute findRoute(String method, String path) {
		if ("POST".equals(method) && "/auth/login".equals(path)) {
			return new RateLimitRoute("auth-login", false);
		}
		if ("POST".equals(method) && "/auth/customer".equals(path)) {
			return new RateLimitRoute("auth-register", false);
		}
		if ("POST".equals(method) && "/customer/recommendations/chat".equals(path)) {
			return new RateLimitRoute("recommendation-chat", true);
		}
		if ("POST".equals(method) && "/payment/checkout".equals(path)) {
			return new RateLimitRoute("checkout", true);
		}
		if ("PUT".equals(method) && "/customer/password".equals(path)) {
			return new RateLimitRoute("password-update", true);
		}
		if ("GET".equals(method) && ("/public/product".equals(path)
				|| path.startsWith("/public/product/"))) {
			return new RateLimitRoute("public-products", false);
		}
		return null;
	}

	private String authenticatedUserOrIp(HttpServletRequest request) {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.isAuthenticated()
				&& !(authentication instanceof AnonymousAuthenticationToken)) {
			return authentication.getName();
		}
		return request.getRemoteAddr();
	}

	private String hash(String value) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is unavailable", exception);
		}
	}

	private void writeError(HttpServletResponse response, int status, String message) throws IOException {
		response.setStatus(status);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.getWriter().write("{\"status\":" + status + ",\"message\":\"" + message + "\"}");
	}

	private record RateLimitRoute(String policyName, boolean userScoped) {
	}
}
