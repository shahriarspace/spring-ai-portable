package com.shahriarrobbani.springai.rag;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class RagConfiguration {

	@Bean
	ChatClient ragChatClient(ChatClient.Builder builder) {
		return builder.build();
	}

}
