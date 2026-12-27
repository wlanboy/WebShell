package com.wlanboy.webshell;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

import jakarta.servlet.DispatcherType;

/**
 * Content-based ETags for the web UI. Together with {@code Cache-Control: no-cache} the browser revalidates on
 * every load and gets a 304 as long as the file is unchanged. Only for the static paths: the filter buffers the
 * whole response, which the command output of /execute does not need.
 */
@Configuration
public class StaticResourceConfig {

	/** For SecurityConfig: Spring Security does not add no-store here. */
	static final RequestMatcher STATIC_FILES = new OrRequestMatcher(
		PathPatternRequestMatcher.withDefaults().matcher("/"),
		PathPatternRequestMatcher.withDefaults().matcher("/index.html"),
		PathPatternRequestMatcher.withDefaults().matcher("/login.html"),
		PathPatternRequestMatcher.withDefaults().matcher("/style.css"),
		PathPatternRequestMatcher.withDefaults().matcher("/favicon.svg"),
		PathPatternRequestMatcher.withDefaults().matcher("/csrf.js"),
		PathPatternRequestMatcher.withDefaults().matcher("/login.js"),
		PathPatternRequestMatcher.withDefaults().matcher("/shell.js"));

	@Bean
	FilterRegistrationBean<ShallowEtagHeaderFilter> staticEtagFilter() {
		ShallowEtagHeaderFilter filter = new ShallowEtagHeaderFilter();
		// Weak ETags: a strong ETag does not fit a compressed response
		filter.setWriteWeakETag(true);
		FilterRegistrationBean<ShallowEtagHeaderFilter> registration = new FilterRegistrationBean<>(filter);
		registration.addUrlPatterns("/index.html", "/login.html", "/style.css", "/favicon.svg",
			"/csrf.js", "/login.js", "/shell.js");
		// Spring forwards "/" to /index.html
		registration.setDispatcherTypes(DispatcherType.REQUEST, DispatcherType.FORWARD);
		return registration;
	}
}
