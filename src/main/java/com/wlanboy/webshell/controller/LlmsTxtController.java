package com.wlanboy.webshell.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Serves src/main/resources/static/llms.txt with a charset. The static resource handler would only
 * send "text/plain" without one.
 */
@RestController
public class LlmsTxtController {

	private static final Resource LLMS_TXT = new ClassPathResource("static/llms.txt");

	@GetMapping(value = "/llms.txt", produces = "text/plain;charset=UTF-8")
	public Resource llmsTxt() {
		return LLMS_TXT;
	}
}
