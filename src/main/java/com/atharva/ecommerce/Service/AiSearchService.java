package com.atharva.ecommerce.Service;

import com.atharva.ecommerce.DTO.SearchFilters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class AiSearchService {

    private static final Logger log = LoggerFactory.getLogger(AiSearchService.class);

    private final ChatClient chatClient;
    private final String systemPrompt;
    private final String groqApiKey;
    private final String groqModel;
    private final RestClient groq;

    // ChatClient.Builder is auto-configured by the Spring AI Google GenAI starter
    // (model, key and temperature live in application.properties). The system
    // prompt is a classpath file so it can be edited and versioned like code.
    public AiSearchService(ChatClient.Builder builder,
                           @Value("classpath:prompts/search-filters.st") Resource systemPrompt,
                           @Value("${groq.api.key:}") String groqApiKey,
                           @Value("${groq.model:openai/gpt-oss-20b}") String groqModel) throws IOException {
        this.chatClient = builder.defaultSystem(systemPrompt).build();
        this.systemPrompt = systemPrompt.getContentAsString(StandardCharsets.UTF_8);
        this.groqApiKey = groqApiKey;
        this.groqModel = groqModel;
        SimpleClientHttpRequestFactory timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(Duration.ofSeconds(5));
        timeouts.setReadTimeout(Duration.ofSeconds(15));
        this.groq = RestClient.builder()
                .baseUrl("https://api.groq.com/openai/v1")
                .requestFactory(timeouts)
                .build();
    }

    // Groq first when a key is set (quick, and not tied to the Google billing
    // account); Gemini if Groq fails or no Groq key is configured.
    public SearchFilters extractFilters(String query) {
        SearchFilters filters;
        if (groqApiKey.isBlank()) {
            filters = askGemini(query);
        } else {
            try {
                filters = askGroq(query);
            } catch (RuntimeException e) {
                log.warn("Groq failed, falling back to Gemini: {}", e.getMessage());
                filters = askGemini(query);
            }
        }
        return filters == null ? null : filters.normalized();
    }

    private SearchFilters askGemini(String query) {
        return chatClient.prompt()
                // Passed as a template param, not concatenated: a query that
                // contains { or } would otherwise break template rendering.
                .user(u -> u.text("Search query: {query}").param("query", query))
                .call()
                .entity(SearchFilters.class);
    }

    // Groq speaks the OpenAI chat API, so a plain RestClient is enough. The same
    // converter Spring AI uses for Gemini supplies the JSON schema and parses it.
    private SearchFilters askGroq(String query) {
        BeanOutputConverter<SearchFilters> converter = new BeanOutputConverter<>(SearchFilters.class);
        Map<String, Object> request = Map.of(
                "model", groqModel,
                "temperature", 0.1,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt + "\n" + converter.getFormat()),
                        Map.of("role", "user", "content", "Search query: " + query)));

        GroqResponse response = groq.post()
                .uri("/chat/completions")
                .headers(h -> h.setBearerAuth(groqApiKey))
                .body(request)
                .retrieve()
                .body(GroqResponse.class);

        return converter.convert(response.choices().get(0).message().content());
    }

    private record GroqResponse(List<Choice> choices) {
        private record Choice(Message message) {
        }

        private record Message(String content) {
        }
    }
}
