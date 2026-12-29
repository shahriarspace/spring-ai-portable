package com.shahriarrobbani.springai.ai;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AiPropertiesTest {

	@Test
	void hidesApiKeyFromToString() {
		AiProperties properties = new AiProperties("http://localhost:11434/v1", "super-secret", "qwen3.5:4b",
				"bge-m3");

		assertThat(properties.toString()).doesNotContain("super-secret").contains("apiKey=***");
	}

}
