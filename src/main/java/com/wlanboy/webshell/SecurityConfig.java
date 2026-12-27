package com.wlanboy.webshell;

import java.io.IOException;
import java.time.Clock;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.ExceptionMappingAuthenticationFailureHandler;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.CacheControlHeadersWriter;
import org.springframework.security.web.header.writers.DelegatingRequestMatcherHeaderWriter;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	private static final String ROLE_SHELL = "SHELL";

	/** Everything comes from this host, no inline scripts or styles. */
	private static final String CONTENT_SECURITY_POLICY = "default-src 'self'; object-src 'none'; "
			+ "base-uri 'none'; form-action 'self'; frame-ancestors 'none'";

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			// The token lives in the XSRF-TOKEN cookie; shell.js sends it as X-XSRF-TOKEN header,
			// login.js as _csrf form field. The plain (non-XOR) handler accepts the raw cookie value
			// in both places. BREACH masking is not needed because the token never appears in a body.
			.csrf(csrf -> csrf
				.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
				.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
			.addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
			.authorizeHttpRequests(requests -> requests
				.requestMatchers("/login.html", "/style.css", "/csrf.js", "/login.js", "/shell.js").permitAll()
				// Browsers load the icon on the login page and ask for /favicon.ico on their own
				.requestMatchers("/favicon.svg", "/favicon.ico").permitAll()
				// Kubernetes probes (Actuator health groups on the main port)
				.requestMatchers("/livez", "/readyz").permitAll()
				// Description for LLMs (llmstxt.org), contains nothing beyond the README
				.requestMatchers("/llms.txt").permitAll()
				.anyRequest().authenticated())
			.formLogin(form -> form
				.loginPage("/login.html")
				.loginProcessingUrl("/login")
				.defaultSuccessUrl("/", true)
				.failureHandler(loginFailureHandler())
				.permitAll())
			.logout(logout -> logout
				.logoutUrl("/logout")
				.logoutSuccessUrl("/login.html?logout"))
			.headers(headers -> headers
				.contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
				// no-store only for the API and the rest; the web UI gets no-cache with an ETag (StaticResourceConfig)
				.cacheControl(cache -> cache.disable())
				.addHeaderWriter(new DelegatingRequestMatcherHeaderWriter(
					new NegatedRequestMatcher(StaticResourceConfig.STATIC_FILES), new CacheControlHeadersWriter())));
		return http.build();
	}

	/** A locked account gets its own message, everything else the generic one. */
	private static AuthenticationFailureHandler loginFailureHandler() {
		ExceptionMappingAuthenticationFailureHandler handler = new ExceptionMappingAuthenticationFailureHandler();
		handler.setDefaultFailureUrl("/login.html?error");
		handler.setExceptionMappings(Map.of(LockedException.class.getName(), "/login.html?locked"));
		return handler;
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	ThrottledUserDetailsService userDetailsService(
			@Value("${userpassword}") String userPassword,
			@Value("${testpassword}") String testPassword) {
		UserDetails user = User.withUsername("user")
			.password(userPassword)
			.roles(ROLE_SHELL)
			.build();
		UserDetails test = User.withUsername("test")
			.password(testPassword)
			.roles(ROLE_SHELL)
			.build();
		return new ThrottledUserDetailsService(new InMemoryUserDetailsManager(user, test),
			new LoginThrottle(Clock.systemUTC()));
	}

	/**
	 * Spring Security loads the CSRF token lazily, so the cookie would only be written once a
	 * request reads it. The static pages never do, therefore this filter forces it on every request.
	 */
	private static final class CsrfCookieFilter extends OncePerRequestFilter {

		@Override
		protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
				FilterChain filterChain) throws ServletException, IOException {
			CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
			if (csrfToken != null) {
				csrfToken.getToken();
			}
			filterChain.doFilter(request, response);
		}
	}
}
