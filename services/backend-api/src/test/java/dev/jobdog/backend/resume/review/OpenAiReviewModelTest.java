package dev.jobdog.backend.resume.review;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.theokanning.openai.completion.chat.ChatMessage;
import dev.jobdog.backend.config.OpenAIProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenAiReviewModelTest {

    private MockRestServiceServer openAi;
    private OpenAiReviewModel model;

    @BeforeEach
    void setUp() throws IOException {
        RestClient.Builder builder = RestClient.builder();
        openAi = MockRestServiceServer.bindTo(builder).build();
        model = new OpenAiReviewModel(builder, new OpenAIProperties("test-key"), new ObjectMapper());
    }

    @Test
    void asksForTheAgreedFormat() {
        openAi.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(jsonPath("$.response_format.type").value("json_schema"))
                .andExpect(jsonPath("$.response_format.json_schema.strict").value(true))
                .andExpect(jsonPath("$.response_format.json_schema.schema.properties.scores.required.length()").value(6))
                .andExpect(jsonPath("$.messages[0].role").value("user"))
                .andRespond(withSuccess(completion("stop"), MediaType.APPLICATION_JSON));

        assertThat(model.answer(List.of(new ChatMessage("user", "hello")))).isEqualTo("{}");
        openAi.verify();
    }

    @Test
    void anAnswerThatWasCutOffIsRefused() {
        openAi.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andRespond(withSuccess(completion("length"), MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> model.answer(List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    private static String completion(String finishReason) {
        return "{\"choices\":[{\"finish_reason\":\"" + finishReason + "\",\"message\":{\"content\":\"{}\"}}]}";
    }
}
