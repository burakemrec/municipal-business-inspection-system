package com.municipality.inspection.scoring.provider;

import com.municipality.inspection.scoring.config.AiProperties;
import com.municipality.inspection.scoring.provider.dto.InspectionAnalysisItem;
import com.municipality.inspection.scoring.provider.dto.InspectionAnalysisRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class OpenRouterInspectionAnalysisProvider
        implements InspectionAnalysisProvider {

    private final AiProperties properties;
    private final RestClient restClient;

    @Autowired
    public OpenRouterInspectionAnalysisProvider(AiProperties properties) {
        this(properties, createRestClient(properties));
    }

    OpenRouterInspectionAnalysisProvider(
            AiProperties properties,
            RestClient restClient) {
        this.properties = properties;
        this.restClient = restClient;
    }

    @Override
    public String generateSummary(InspectionAnalysisRequest request) {
        OpenRouterResponse response = restClient.post()
                .uri("/chat/completions")
                .header("Authorization", "Bearer " + properties.apiKey())
                .body(Map.of(
                        "model", properties.model(),
                        "temperature", 0.2,
                        "max_tokens", 250,
                        "messages", List.of(
                                Map.of(
                                        "role", "system",
                                        "content", systemPrompt()
                                ),
                                Map.of(
                                        "role", "user",
                                        "content", userPrompt(request)
                                )
                        )
                ))
                .retrieve()
                .body(OpenRouterResponse.class);

        if (response == null) {
            throw new IllegalStateException(
                    "OpenRouter boş yanıt döndürdü"
            );
        }
        return safeList(response.choices())
                .stream()
                .map(OpenRouterChoice::message)
                .filter(message -> message != null)
                .map(OpenRouterMessage::content)
                .filter(text -> text != null && !text.isBlank())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "OpenRouter metin özeti döndürmedi"
                ));
    }

    private static RestClient createRestClient(AiProperties properties) {
        Duration timeout = Duration.ofSeconds(properties.timeoutSeconds());
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .build();
        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(timeout);
        return RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    private String systemPrompt() {
        return """
                Sen bir belediye denetim sonuçları açıklama yardımcısısın.
                Türkçe, tarafsız ve en fazla 3 cümlelik bir özet yaz.
                Verilen resmî puanı değiştirme, yeni puan veya bilgi üretme.
                Yalnızca gönderilen kriter sonuçlarına dayan.
                """;
    }

    private String userPrompt(InspectionAnalysisRequest request) {
        StringBuilder prompt = new StringBuilder("""
                İşletme: %s
                Resmî puan: %s/10
                Kriter sonuçları:
                """.formatted(
                request.businessName(),
                request.deterministicScore().toPlainString()
        ));
        for (InspectionAnalysisItem item : request.results()) {
            prompt.append("- ")
                    .append(item.criterionName())
                    .append(": ")
                    .append(item.resultStatus());
            if (item.publicNote() != null
                    && !item.publicNote().isBlank()) {
                prompt.append(" (").append(item.publicNote()).append(")");
            }
            prompt.append('\n');
        }
        return prompt.toString();
    }

    private static <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private record OpenRouterResponse(List<OpenRouterChoice> choices) {
    }

    private record OpenRouterChoice(OpenRouterMessage message) {
    }

    private record OpenRouterMessage(String content) {
    }
}
