package com.municipality.inspection.scoring.provider;

import com.municipality.inspection.scoring.config.AiProperties;
import com.municipality.inspection.scoring.provider.dto.InspectionAnalysisItem;
import com.municipality.inspection.scoring.provider.dto.InspectionAnalysisRequest;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class OpenAiInspectionAnalysisProvider
        implements InspectionAnalysisProvider {

    private final AiProperties properties;
    private final RestClient restClient;

    public OpenAiInspectionAnalysisProvider(AiProperties properties) {
        this.properties = properties;
        Duration timeout = Duration.ofSeconds(properties.timeoutSeconds());
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .build();
        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(timeout);
        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public String generateSummary(InspectionAnalysisRequest request) {
        OpenAiResponse response = restClient.post()
                .uri("/responses")
                .header("Authorization", "Bearer " + properties.apiKey())
                .body(Map.of(
                        "model", properties.model(),
                        "store", false,
                        "max_output_tokens", 250,
                        "input", prompt(request)
                ))
                .retrieve()
                .body(OpenAiResponse.class);

        if (response == null) {
            throw new IllegalStateException("AI sağlayıcısı boş yanıt döndürdü");
        }
        return safeList(response.output())
                .stream()
                .flatMap(item -> safeList(item.content()).stream())
                .filter(content -> "output_text".equals(content.type()))
                .map(OpenAiContent::text)
                .filter(text -> text != null && !text.isBlank())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "AI sağlayıcısı metin özeti döndürmedi"
                ));
    }

    private static <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private String prompt(InspectionAnalysisRequest request) {
        StringBuilder prompt = new StringBuilder("""
                Türkçe, tarafsız ve en fazla 3 cümlelik belediye denetim özeti yaz.
                Kesin puanı değiştirme veya yeni puan üretme.
                İşletme: %s
                Resmi puan: %s/10
                Sonuçlar:
                """.formatted(
                request.businessName(),
                request.deterministicScore().toPlainString()
        ));
        for (InspectionAnalysisItem item : request.results()) {
            prompt.append("- ")
                    .append(item.criterionName())
                    .append(": ")
                    .append(item.resultStatus());
            if (item.publicNote() != null) {
                prompt.append(" (").append(item.publicNote()).append(")");
            }
            prompt.append('\n');
        }
        return prompt.toString();
    }

    private record OpenAiResponse(List<OpenAiOutput> output) {
    }

    private record OpenAiOutput(List<OpenAiContent> content) {
    }

    private record OpenAiContent(String type, String text) {
    }
}
