package com.shahriarrobbani.springai.support;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("mock")
class SupportApiIntegrationTest {

	private final HttpClient http = HttpClient.newHttpClient();

	@Value("${local.server.port}")
	private int port;

	@Test
	void answersQuestionWithMockModel() throws Exception {
		HttpResponse<String> response = post("/api/support/answer",
				"{\"question\":\"How do I reset my password?\"}");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("Mock support reply: How do I reset my password?");
	}

	@Test
	void rejectsBlankQuestionWithProblemDetail() throws Exception {
		HttpResponse<String> response = post("/api/support/answer", "{\"question\":\"   \"}");

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body()).contains("invalid_request");
	}

	@Test
	void exposesHealthEndpoint() throws Exception {
		HttpRequest request = HttpRequest.newBuilder(uri("/actuator/health")).GET().build();
		HttpResponse<String> response = this.http.send(request, HttpResponse.BodyHandlers.ofString());

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("\"status\":\"UP\"");
	}

	private HttpResponse<String> post(String path, String body) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(uri(path))
			.header("Content-Type", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString(body))
			.build();
		return this.http.send(request, HttpResponse.BodyHandlers.ofString());
	}

	private URI uri(String path) {
		return URI.create("http://localhost:" + this.port + path);
	}

}
