package com.shahriarrobbani.springai.rag;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

final class HashingEmbeddingModel implements EmbeddingModel {

	private static final Pattern TOKEN_PATTERN = Pattern.compile("[a-z0-9]+");

	private final int dimensions;

	HashingEmbeddingModel(int dimensions) {
		this.dimensions = dimensions;
	}

	@Override
	public EmbeddingResponse call(EmbeddingRequest request) {
		List<String> instructions = request.getInstructions();
		List<Embedding> embeddings = new ArrayList<>(instructions.size());
		for (int index = 0; index < instructions.size(); index++) {
			embeddings.add(new Embedding(embedText(instructions.get(index)), index));
		}
		return new EmbeddingResponse(embeddings);
	}

	@Override
	public float[] embed(Document document) {
		return embedText(document.getText());
	}

	@Override
	public int dimensions() {
		return this.dimensions;
	}

	private float[] embedText(String text) {
		float[] vector = new float[this.dimensions];
		if (text == null) {
			return vector;
		}
		Matcher matcher = TOKEN_PATTERN.matcher(text.toLowerCase(Locale.ROOT));
		while (matcher.find()) {
			int bucket = Math.floorMod(fnv1a(matcher.group()), this.dimensions);
			vector[bucket] += 1.0f;
		}
		double norm = 0.0;
		for (float value : vector) {
			norm += value * value;
		}
		if (norm > 0.0) {
			float scale = (float) (1.0 / Math.sqrt(norm));
			for (int index = 0; index < vector.length; index++) {
				vector[index] *= scale;
			}
		}
		return vector;
	}

	private static int fnv1a(String token) {
		int hash = 0x811c9dc5;
		for (int index = 0; index < token.length(); index++) {
			hash ^= token.charAt(index);
			hash *= 0x01000193;
		}
		return hash;
	}

}
