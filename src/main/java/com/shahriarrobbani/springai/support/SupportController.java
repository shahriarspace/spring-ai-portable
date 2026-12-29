package com.shahriarrobbani.springai.support;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/support")
@RequiredArgsConstructor
class SupportController {

	private final SupportAssistant supportAssistant;

	private final SupportChatService supportChatService;

	@PostMapping("/answer")
	SupportAnswer answer(@Valid @RequestBody SupportQuestion question) {
		return this.supportAssistant.answer(question);
	}

	@PostMapping("/conversations/{conversationId}/messages")
	SupportAnswer chat(@PathVariable String conversationId, @Valid @RequestBody SupportQuestion question) {
		return this.supportChatService.chat(conversationId, question.question());
	}

	@PostMapping(value = "/conversations/{conversationId}/messages/stream",
			produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	Flux<ServerSentEvent<String>> stream(@PathVariable String conversationId,
			@Valid @RequestBody SupportQuestion question) {
		return this.supportChatService.stream(conversationId, question.question())
			.map(content -> ServerSentEvent.builder(content).build());
	}

}
