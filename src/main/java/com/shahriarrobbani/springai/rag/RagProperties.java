package com.shahriarrobbani.springai.rag;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("rag")
public record RagProperties(
		@Min(1) @Max(20) int topK,
		@DecimalMin("0.0") @DecimalMax("1.0") double similarityThreshold,
		@Min(20) @Max(2000) int chunkSize,
		@Min(0) int chunkOverlap,
		@Min(1) @Max(2000) int embeddingDimensions) {
}
