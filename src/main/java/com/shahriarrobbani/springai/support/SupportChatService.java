package com.shahriarrobbani.springai.support;

import lombok.RequiredArgsConstructor;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import reactor.core.publisher.Flux;

@Service
@RequiredArgsConstructor
class SupportChatService {

	private static final String EMPTY_REPLY = "No answer was returned.";

	@Qualifier("conversationChatClient")
	private final ChatClient conversationChatClient;

	SupportAnswer chat(String conversationId, String question) {
		String content = this.conversationChatClient.prompt()
			.user(question)
			.advisors(SessionAdvisors.session(conversationId))
			.call()
			.content();
		return new SupportAnswer(replyOrDefault(content));
	}

	Flux<String> stream(String conversationId, String question) {
		return this.conversationChatClient.prompt()
			.user(question)
			.advisors(SessionAdvisors.session(conversationId))
			.stream()
			.content()
			.map(SupportChatService::replyOrDefault);
	}

	private static String replyOrDefault(String content) {
		return StringUtils.hasText(content) ? content.trim() : EMPTY_REPLY;
	}

}
