package com.krikbuzz.live.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.Semaphore;

@Service
public class GeminiAiProvider implements AiProvider {
    private final HttpClient client;
    private final ObjectMapper mapper;
    private final String provider, model, key;
    private final boolean externalRequestsEnabled;
    private final Semaphore slots = new Semaphore(2);
    public GeminiAiProvider(ObjectMapper mapper, @Value("${AI_PROVIDER:none}") String provider,
                            @Value("${GEMINI_MODEL:}") String model, @Value("${GEMINI_API_KEY:}") String key,
                            @Value("${AI_EXTERNAL_REQUESTS_ENABLED:false}") boolean externalRequestsEnabled) {
        this.mapper=mapper; this.provider=provider; this.model=model; this.key=key; this.externalRequestsEnabled=externalRequestsEnabled;
        this.client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    }
    @Override public Optional<String> generate(String instruction, String input) {
        if (!externalRequestsEnabled || !"gemini".equalsIgnoreCase(provider) || key.isBlank() || !model.matches("[A-Za-z0-9._-]+") || !slots.tryAcquire()) return Optional.empty();
        try {
            var body=Map.of("systemInstruction",Map.of("parts",List.of(Map.of("text",instruction))),
                    "contents",List.of(Map.of("parts",List.of(Map.of("text",input)))),
                    "generationConfig",Map.of("maxOutputTokens",128));
            var request=HttpRequest.newBuilder(URI.create("https://generativelanguage.googleapis.com/v1beta/models/"+model+":generateContent"))
                    .timeout(Duration.ofSeconds(8)).header("x-goog-api-key",key).header("Content-Type","application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body))).build();
            var response=client.send(request,HttpResponse.BodyHandlers.ofString());
            if(response.statusCode()!=200 || response.body().length()>65536)return Optional.empty();
            String text=mapper.readTree(response.body()).path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("").trim();
            return text.isEmpty()?Optional.empty():Optional.of(text);
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); return Optional.empty(); }
        catch (Exception e) { return Optional.empty(); }
        finally { slots.release(); }
    }
}
