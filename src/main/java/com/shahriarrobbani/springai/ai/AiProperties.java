package com.shahriarrobbani.springai.ai;

import jakarta.validation.constraints.NotBlank;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("ai")
public record AiProperties(
		@NotBlank String baseUrl,
		@NotBlank String apiKey,
		@NotBlank String chatModel,
		@NotBlank String embeddingModel) {

	@Override
	public String toString() {
		return "AiProperties[baseUrl=" + this.baseUrl + ", apiKey=***, chatModel=" + this.chatModel
				+ ", embeddingModel=" + this.embeddingModel + "]";
	}

}
