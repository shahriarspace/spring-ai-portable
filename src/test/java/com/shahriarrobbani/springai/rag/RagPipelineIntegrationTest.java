package com.shahriarrobbani.springai.rag;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("mock")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RagPipelineIntegrationTest {

	private static final Pattern SOURCE_PATTERN = Pattern.compile("\"source\":\"([^\"]+)\"");

	private final HttpClient http = HttpClient.newHttpClient();

	@Value("${local.server.port}")
	private int port;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	@Order(1)
	void reindexesMarkdownAndTextCorpus() throws Exception {
		HttpResponse<String> response = post("/api/rag/reindex?force=true", "");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("\"sourcesScanned\":5")
			.contains("\"sourcesReindexed\":5")
			.contains("\"sourcesSkipped\":0");
		assertThat(chunksWritten(response.body())).isGreaterThanOrEqualTo(5);
	}

	@Test
	@Order(2)
	void skipsUnchangedSourcesOnSecondRun() throws Exception {
		HttpResponse<String> response = post("/api/rag/reindex", "");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("\"sourcesScanned\":5")
			.contains("\"sourcesSkipped\":5")
			.contains("\"sourcesReindexed\":0")
			.contains("\"chunksWritten\":0");
	}

	@Test
	@Order(3)
	void answersWithCitationsFromPasswordResetSource() throws Exception {
		HttpResponse<String> response = post("/api/rag/answer",
				"{\"question\":\"How do I reset my password?\",\"similarityThreshold\":0.05}");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("\"answer\":\"Mock support reply: How do I reset my password?\"")
			.contains("\"marker\":1,\"source\":\"password-reset.md\"");
	}

	@Test
	@Order(4)
	void filtersCitationsBySource() throws Exception {
		HttpResponse<String> response = post("/api/rag/answer",
				"{\"question\":\"How do I reset my password?\",\"similarityThreshold\":0.0,\"source\":\"billing-plans.md\"}");

		assertThat(response.statusCode()).isEqualTo(200);
		Matcher matcher = SOURCE_PATTERN.matcher(response.body());
		assertThat(matcher.find()).isTrue();
		while (matcher.find()) {
			assertThat(matcher.group(1)).isEqualTo("billing-plans.md");
		}
		assertThat(response.body()).doesNotContain("\"source\":\"password-reset.md\"");
	}

	@Test
	@Order(5)
	void returnsNoContextReplyWhenThresholdIsTooHigh() throws Exception {
		HttpResponse<String> response = post("/api/rag/answer",
				"{\"question\":\"How do I reset my password?\",\"similarityThreshold\":0.999}");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("I could not find a grounded answer in the indexed sources.")
			.contains("\"citations\":[]");
	}

	@Test
	@Order(6)
	void rejectsBlankQuestion() throws Exception {
		HttpResponse<String> response = post("/api/rag/answer", "{\"question\":\"   \"}");

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body()).contains("invalid_request");
	}

	@Test
	@Order(7)
	void blocksReindexWhenEmbeddingLockDiffersAndAllowsForcedRebuild() throws Exception {
		this.jdbcTemplate.update("UPDATE RAG_INDEX_LOCK SET embedding_model = 'old-model' WHERE id = 1");

		HttpResponse<String> blocked = post("/api/rag/reindex", "");
		assertThat(blocked.statusCode()).isEqualTo(409);
		assertThat(blocked.body()).contains("embedding_model_mismatch");

		HttpResponse<String> forced = post("/api/rag/reindex?force=true", "");
		assertThat(forced.statusCode()).isEqualTo(200);
		assertThat(forced.body()).contains("\"sourcesReindexed\":5");

		String lockModel = this.jdbcTemplate.queryForObject(
				"SELECT embedding_model FROM RAG_INDEX_LOCK WHERE id = 1", String.class);
		assertThat(lockModel).isEqualTo("mock");

		HttpResponse<String> answer = post("/api/rag/answer",
				"{\"question\":\"How do I reset my password?\",\"similarityThreshold\":0.05}");
		assertThat(answer.statusCode()).isEqualTo(200);
		assertThat(answer.body()).contains("\"source\":\"password-reset.md\"");
	}

	private int chunksWritten(String body) {
		Matcher matcher = Pattern.compile("\"chunksWritten\":(\\d+)").matcher(body);
		assertThat(matcher.find()).isTrue();
		return Integer.parseInt(matcher.group(1));
	}

	private HttpResponse<String> post(String path, String body) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + path))
			.header("Content-Type", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString(body))
			.build();
		return this.http.send(request, HttpResponse.BodyHandlers.ofString());
	}

}
