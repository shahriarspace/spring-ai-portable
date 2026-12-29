package com.shahriarrobbani.springai.support;

import java.util.List;
import java.util.Objects;

import reactor.core.publisher.Flux;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

final class MockChatModel implements ChatModel {

	private static final String REPLY_PREFIX = "Mock support reply: ";

	@Override
	public ChatResponse call(Prompt prompt) {
		String question = prompt.getInstructions()
			.stream()
			.filter(UserMessage.class::isInstance)
			.map(Message::getText)
			.filter(Objects::nonNull)
			.reduce((first, last) -> last)
			.orElse("");
		return response(REPLY_PREFIX + question);
	}

	@Override
	public Flux<ChatResponse> stream(Prompt prompt) {
		return Flux.just(call(prompt));
	}

	private static ChatResponse response(String text) {
		return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
	}

}
