package com.shahriarrobbani.springai.rag;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.shahriarrobbani.springai.rag.RagIndexRepository.IndexLock;
import com.shahriarrobbani.springai.rag.RagIndexRepository.SourceRecord;
import com.shahriarrobbani.springai.ai.AiProperties;

import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

@Service
class RagIngestionService {

	private static final List<String> CORPUS_PATTERNS = List.of("classpath*:rag/corpus/*.md",
			"classpath*:rag/corpus/*.txt");

	private final VectorStore vectorStore;

	private final RagIndexRepository repository;

	private final AiProperties aiProperties;

	private final RagProperties ragProperties;

	private final PathMatchingResourcePatternResolver resourceResolver = new PathMatchingResourcePatternResolver();

	private final TokenTextSplitter splitter;

	RagIngestionService(VectorStore vectorStore, RagIndexRepository repository, AiProperties aiProperties,
			RagProperties ragProperties) {
		this.vectorStore = vectorStore;
		this.repository = repository;
		this.aiProperties = aiProperties;
		this.ragProperties = ragProperties;
		this.splitter = TokenTextSplitter.builder()
			.withChunkSize(ragProperties.chunkSize())
			.withChunkOverlap(ragProperties.chunkOverlap())
			.withMinChunkSizeChars(40)
			.withMinChunkLengthToEmbed(5)
			.withMaxNumChunks(1000)
			.withKeepSeparator(true)
			.build();
	}

	ReindexReport reindex(boolean force) {
		String currentModel = this.aiProperties.embeddingModel();
		int currentDimensions = this.ragProperties.embeddingDimensions();
		Optional<IndexLock> lock = this.repository.findLock();
		boolean mismatch = lock.isPresent() && (!lock.get().embeddingModel().equals(currentModel)
				|| lock.get().embeddingDimensions() != currentDimensions);
		if (mismatch && !force) {
			throw new EmbeddingModelMismatchException("Index lock is " + lock.get().embeddingModel() + " ("
					+ lock.get().embeddingDimensions() + " dimensions); configured model is " + currentModel + " ("
					+ currentDimensions + " dimensions).");
		}
		if (mismatch) {
			for (SourceRecord record : this.repository.findSources()) {
				deleteSourceVectors(record.source());
			}
			this.repository.deleteAllSources();
			this.repository.saveLock(currentModel, currentDimensions);
		}
		else if (lock.isEmpty()) {
			this.repository.saveLock(currentModel, currentDimensions);
		}

		int scanned = 0;
		int skipped = 0;
		int reindexed = 0;
		int chunksWritten = 0;
		for (Resource resource : loadCorpus()) {
			scanned++;
			String source = Objects.requireNonNull(resource.getFilename(), "Corpus resource without filename");
			String content = read(resource);
			String contentHash = sha256(content);
			Optional<SourceRecord> existing = this.repository.findSource(source);
			boolean unchanged = existing.isPresent() && existing.get().contentHash().equals(contentHash)
					&& existing.get().embeddingModel().equals(currentModel);
			if (!force && unchanged) {
				skipped++;
				continue;
			}
			if (existing.isPresent()) {
				deleteSourceVectors(source);
			}
			List<Document> chunks = toChunks(source, content, contentHash, currentModel);
			if (!chunks.isEmpty()) {
				this.vectorStore.add(chunks);
			}
			this.repository.saveSource(source, contentHash, currentModel, chunks.size());
			reindexed++;
			chunksWritten += chunks.size();
		}
		return new ReindexReport(scanned, skipped, reindexed, chunksWritten);
	}

	private void deleteSourceVectors(String source) {
		this.vectorStore.delete(new FilterExpressionBuilder().eq("source", source).build());
	}

	private List<Document> toChunks(String source, String content, String contentHash, String embeddingModel) {
		List<Document> split = this.splitter.split(new Document(content));
		List<Document> chunks = new ArrayList<>();
		int total = split.size();
		for (int index = 0; index < total; index++) {
			String text = split.get(index).getText();
			if (text == null || text.isBlank()) {
				continue;
			}
			Map<String, Object> metadata = new LinkedHashMap<>();
			metadata.put("source", source);
			metadata.put("chunkIndex", index);
			metadata.put("chunkCount", total);
			metadata.put("contentHash", contentHash);
			metadata.put("embeddingModel", embeddingModel);
			String id = sha256(source + ":" + index + ":" + text);
			chunks.add(Document.builder().id(id).text(text).metadata(metadata).build());
		}
		return chunks;
	}

	private List<Resource> loadCorpus() {
		List<Resource> resources = new ArrayList<>();
		for (String pattern : CORPUS_PATTERNS) {
			try {
				resources.addAll(Arrays.asList(this.resourceResolver.getResources(pattern)));
			}
			catch (IOException exception) {
				throw new UncheckedIOException("Cannot scan corpus pattern " + pattern, exception);
			}
		}
		resources.sort(Comparator.comparing(resource -> Objects.requireNonNull(resource.getFilename())));
		return resources;
	}

	private static String read(Resource resource) {
		try (InputStream input = resource.getInputStream()) {
			return new String(input.readAllBytes(), StandardCharsets.UTF_8);
		}
		catch (IOException exception) {
			throw new UncheckedIOException("Cannot read corpus resource " + resource.getFilename(), exception);
		}
	}

	private static String sha256(String value) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is not available", exception);
		}
	}

}
