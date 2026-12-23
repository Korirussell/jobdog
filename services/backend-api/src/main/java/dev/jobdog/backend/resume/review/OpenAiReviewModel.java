package dev.jobdog.backend.resume.review;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.theokanning.openai.completion.chat.ChatMessage;
import dev.jobdog.backend.config.OpenAIProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class OpenAiReviewModel implements ReviewModel {

    public static final String MODEL = "gpt-4o-mini";
    private static final String ADDRESS = "https://api.openai.com/v1/chat/completions";
    private static final int MAX_ANSWER_TOKENS = 5000;

    private final RestClient http;
    private final JsonNode schema;

    @Autowired
    public OpenAiReviewModel(OpenAIProperties properties, ObjectMapper json) throws IOException {
        this(RestClient.builder().requestFactory(withTimeouts()), properties, json);
    }

    OpenAiReviewModel(RestClient.Builder builder, OpenAIProperties properties, ObjectMapper json) throws IOException {
        this.http = builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiKey()).build();
        this.schema = json.readTree(ReviewResources.read("schema.json"));
    }

    @Override
    public String answer(List<ChatMessage> messages) {
        JsonNode response = http.post().uri(ADDRESS)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "model", MODEL,
                        "temperature", 0,
                        "max_tokens", MAX_ANSWER_TOKENS,
                        "messages", messages.stream()
                                .map(message -> Map.of("role", message.getRole(), "content", message.getContent())).toList(),
                        "response_format", Map.of("type", "json_schema",
                                "json_schema", Map.of("name", "resume_review", "strict", true, "schema", schema))))
                .retrieve()
                .body(JsonNode.class);

        JsonNode choice = response == null ? null : response.path("choices").path(0);
        if (choice == null || !"stop".equals(choice.path("finish_reason").asText())
                || !choice.path("message").path("content").isTextual()) {
            throw new IllegalArgumentException("Unusable review: the answer is incomplete");
        }
        return choice.path("message").path("content").asText();
    }

    private static SimpleClientHttpRequestFactory withTimeouts() {
        SimpleClientHttpRequestFactory requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(10));
        requests.setReadTimeout(Duration.ofSeconds(90));
        return requests;
    }
}
