package com.wlanboy.webshell;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Browsers that ask for /favicon.ico directly get the SVG icon instead of a 404. */
@Configuration
public class FaviconConfig implements WebMvcConfigurer {

	@Override
	public void addViewControllers(ViewControllerRegistry registry) {
		registry.addRedirectViewController("/favicon.ico", "/favicon.svg")
			.setStatusCode(HttpStatus.MOVED_PERMANENTLY);
	}
}
