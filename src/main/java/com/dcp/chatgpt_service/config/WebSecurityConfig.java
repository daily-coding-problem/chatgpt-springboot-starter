package com.dcp.chatgpt_service.config;

import com.dcp.chatgpt_service.config.properties.Properties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.List;

@Configuration
public class WebSecurityConfig {

	private static final String BEARER = "Bearer ";

	private final Properties.Cors webSecurity;
	private final String serviceToken;

	public WebSecurityConfig(Properties properties) {
		this.webSecurity = properties.getCors();
		this.serviceToken = properties.getServiceToken();
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		// Configure CORS
		http.cors(cors -> cors.configurationSource(corsConfigurationSource()));

		// Configure headers disabling frame options and XSS protection
		http.headers(headers -> {
			headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::disable);
			headers.xssProtection(HeadersConfigurer.XXssConfig::disable);
		});

		// Disable CSRF
		http.csrf(AbstractHttpConfigurer::disable);

		// Every OpenAI call is billed to the owner's key, so no route or profile is exempt
		http.authorizeHttpRequests(auth -> auth.anyRequest().access((authentication, context) ->
			new AuthorizationDecision(carriesServiceToken(context.getRequest()))));

		http.exceptionHandling(handling -> handling.authenticationEntryPoint((request, response, exception) -> {
			response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		}));

		// By default Spring Security keeps a session in memory for each request it refuses
		http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

		return http.build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(webSecurity.getAllowedOrigins());
		configuration.setAllowedMethods(List.of("POST", "GET"));
		configuration.setAllowedHeaders(Collections.singletonList("*"));

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);

		return source;
	}

	private boolean carriesServiceToken(HttpServletRequest request) {
		String header = request.getHeader(HttpHeaders.AUTHORIZATION);

		// An unset token refuses everyone. The scheme's name is case-insensitive (RFC 9110); the token is not.
		if (serviceToken == null || serviceToken.isBlank()
			|| header == null || !header.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
			return false;
		}

		// Constant time, so response timing does not reveal how much of a guess matched
		return MessageDigest.isEqual(header.substring(BEARER.length()).getBytes(StandardCharsets.UTF_8),
			serviceToken.getBytes(StandardCharsets.UTF_8));
	}
}
