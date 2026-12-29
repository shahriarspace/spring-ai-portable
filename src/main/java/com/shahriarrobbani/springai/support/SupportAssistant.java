package com.shahriarrobbani.springai.support;

import lombok.RequiredArgsConstructor;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class SupportAssistant {

	private static final String EMPTY_REPLY = "No answer was returned.";

	private final ChatClient chatClient;

	public SupportAnswer answer(SupportQuestion question) {
		String content = this.chatClient.prompt().user(question.question()).call().content();
		return new SupportAnswer(StringUtils.hasText(content) ? content.trim() : EMPTY_REPLY);
	}

}
