package com.shahriarrobbani.springai.support;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@Profile("mock")
class MockAiConfiguration {

	@Bean
	ChatModel mockChatModel() {
		return new MockChatModel();
	}

}
