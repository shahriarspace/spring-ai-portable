package com.shahriarrobbani.springai.support;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/support")
@RequiredArgsConstructor
class SupportController {

	private final SupportAssistant supportAssistant;

	@PostMapping("/answer")
	SupportAnswer answer(@Valid @RequestBody SupportQuestion question) {
		return this.supportAssistant.answer(question);
	}

}
