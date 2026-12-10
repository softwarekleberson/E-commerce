package com.cleancode.ecommerce.shared.config.cors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/*
 * Essa classe serve para configurar as regras globais de CORS
 * (Cross-Origin Resource Sharing) da API. O CORS é um mecanismo
 * de segurança dos navegadores que, por padrão, bloqueia requisições
 * HTTP vindas de origens (domínios ou portas) diferentes de onde a API
 * está hospedada.
 * 
 * */

@Configuration
public class GlobalCorsConfig {

	private final List<String> allowedOrigins;

	public GlobalCorsConfig(@Value("${app.cors.allowed-origins}") List<String> allowedOrigins) {
		this.allowedOrigins = allowedOrigins;
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration config = new CorsConfiguration();

		config.setAllowedOrigins(allowedOrigins);
		
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));

		config.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN"));

		config.setAllowCredentials(true);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);

		return source;
	}
}