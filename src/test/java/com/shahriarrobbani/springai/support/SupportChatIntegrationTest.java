package com.shahriarrobbani.springai.support;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.session.EventFilter;
import org.springframework.ai.session.EventType;
import org.springframework.ai.session.SessionEvent;
import org.springframework.ai.session.SessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;

import reactor.core.publisher.Flux;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("mock")
class SupportChatIntegrationTest {

	private final HttpClient http = HttpClient.newHttpClient();

	@Value("${local.server.port}")
	private int port;

	@Autowired
	private SessionService sessionService;

	@Autowired
	private RecordingChatModel chatModel;

	@BeforeEach
	void resetPrompts() {
		this.chatModel.clear();
	}

	@Test
	void remembersConversationHistoryAcrossRequests() throws Exception {
		String conversationId = "history-" + UUID.randomUUID();

		HttpResponse<String> first = postChat(conversationId, "First question");
		HttpResponse<String> second = postChat(conversationId, "Second question");

		assertThat(first.statusCode()).isEqualTo(200);
		assertThat(second.statusCode()).isEqualTo(200);
		assertThat(second.body()).contains("Mock support reply: Second question");

		List<Message> secondPrompt = this.chatModel.lastConversationPrompt();
		assertThat(secondPrompt).extracting(Message::getText)
			.containsExactly("First question", "Mock support reply: First question", "Second question");

		List<Message> active = this.sessionService.getActiveMessages(conversationId);
		assertThat(active).extracting(Message::getText)
			.containsExactly("First question", "Mock support reply: First question", "Second question",
					"Mock support reply: Second question");
	}

	@Test
	void keepsConversationsIsolatedBySessionId() throws Exception {
		String conversationA = "isolation-a-" + UUID.randomUUID();
		String conversationB = "isolation-b-" + UUID.randomUUID();

		postChat(conversationA, "Only in conversation A");
		postChat(conversationB, "Only in conversation B");

		List<Message> promptB = this.chatModel.lastConversationPrompt();
		assertThat(promptB).extracting(Message::getText).containsExactly("Only in conversation B");
		assertThat(promptB).extracting(Message::getText).noneMatch(text -> text.contains("conversation A"));
		assertThat(this.sessionService.getActiveMessages(conversationB)).hasSize(2);
		assertThat(this.sessionService.getActiveMessages(conversationA)).hasSize(2);
	}

	@Test
	void compactsActiveViewAfterTurnThresholdAndKeepsLog() throws Exception {
		String conversationId = "compaction-" + UUID.randomUUID();

		for (int turn = 1; turn <= 5; turn++) {
			HttpResponse<String> response = postChat(conversationId, "Turn " + turn);
			assertThat(response.statusCode()).isEqualTo(200);
		}

		List<Message> active = this.sessionService.getActiveMessages(conversationId);
		assertThat(active).extracting(Message::getText)
			.containsExactly("Turn 4", "Mock support reply: Turn 4", "Turn 5", "Mock support reply: Turn 5");

		List<SessionEvent> log = this.sessionService.getEvents(conversationId, EventFilter.all());
		assertThat(log).filteredOn(event -> event.getType().equals(EventType.MESSAGE))
			.hasSize(10);
		assertThat(log).filteredOn(event -> event.getType().equals(EventType.COMPACTION))
			.hasSize(1);
	}

	@Test
	void compactsWhenTokenThresholdFiresBeforeTurnThreshold() throws Exception {
		String conversationId = "token-compaction-" + UUID.randomUUID();
		String longMessage = "alpha beta gamma delta ".repeat(80);

		for (int turn = 1; turn <= 3; turn++) {
			HttpResponse<String> response = postChat(conversationId, turn + " " + longMessage);
			assertThat(response.statusCode()).isEqualTo(200);
		}

		List<Message> active = this.sessionService.getActiveMessages(conversationId);
		assertThat(active).hasSize(4);
		assertThat(active.get(0).getText()).startsWith("2 ");
		assertThat(active.get(2).getText()).startsWith("3 ");
		assertThat(this.sessionService.getEvents(conversationId, EventFilter.all()))
			.filteredOn(event -> event.getType().equals(EventType.COMPACTION))
			.hasSize(1);
	}

	@Test
	void streamsReplyAndStoresItWhenStreamCompletes() throws Exception {
		String conversationId = "stream-" + UUID.randomUUID();

		HttpResponse<String> response = postStream(conversationId, "Stream this question");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.headers().firstValue("content-type")).hasValueSatisfying(
				value -> assertThat(value).startsWith("text/event-stream"));
		assertThat(response.body()).contains("Mock support reply: Stream this question");

		List<Message> active = awaitActiveMessages(conversationId, 2);
		assertThat(active).extracting(Message::getText)
			.containsExactly("Stream this question", "Mock support reply: Stream this question");
	}

	@Test
	void rejectsBlankQuestionOnConversationEndpoint() throws Exception {
		String conversationId = "blank-" + UUID.randomUUID();

		HttpResponse<String> response = postChat(conversationId, "   ");

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body()).contains("invalid_request");
	}

	private List<Message> awaitActiveMessages(String conversationId, int expectedSize) throws InterruptedException {
		long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
		List<Message> active = this.sessionService.getActiveMessages(conversationId);
		while (active.size() < expectedSize && System.nanoTime() < deadline) {
			Thread.sleep(50);
			active = this.sessionService.getActiveMessages(conversationId);
		}
		return active;
	}

	private HttpResponse<String> postChat(String conversationId, String question) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(uri("/api/support/conversations/" + conversationId + "/messages"))
			.header("Content-Type", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString("{\"question\":\"" + question + "\"}"))
			.build();
		return this.http.send(request, HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> postStream(String conversationId, String question) throws Exception {
		HttpRequest request = HttpRequest
			.newBuilder(uri("/api/support/conversations/" + conversationId + "/messages/stream"))
			.header("Content-Type", "application/json")
			.header("Accept", "text/event-stream")
			.POST(HttpRequest.BodyPublishers.ofString("{\"question\":\"" + question + "\"}"))
			.build();
		return this.http.send(request, HttpResponse.BodyHandlers.ofString());
	}

	private URI uri(String path) {
		return URI.create("http://localhost:" + this.port + path);
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class RecordingModelConfiguration {

		@Bean
		@Primary
		RecordingChatModel recordingChatModel() {
			return new RecordingChatModel();
		}

	}

	static final class RecordingChatModel implements ChatModel {

		private final List<List<Message>> prompts = new CopyOnWriteArrayList<>();

		@Override
		public ChatResponse call(Prompt prompt) {
			List<Message> instructions = List.copyOf(prompt.getInstructions());
			this.prompts.add(instructions);
			String question = instructions.stream()
				.filter(UserMessage.class::isInstance)
				.map(Message::getText)
				.filter(Objects::nonNull)
				.reduce((first, last) -> last)
				.orElse("");
			return new ChatResponse(
					List.of(new Generation(new AssistantMessage("Mock support reply: " + question))));
		}

		@Override
		public Flux<ChatResponse> stream(Prompt prompt) {
			return Flux.just(call(prompt));
		}

		List<Message> lastConversationPrompt() {
			List<Message> last = this.prompts.get(this.prompts.size() - 1);
			return last.stream()
				.filter(message -> message.getMessageType() != MessageType.SYSTEM)
				.toList();
		}

		void clear() {
			this.prompts.clear();
		}

	}

}
