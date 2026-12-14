package com.municipality.inspection.scoring.provider;

import com.municipality.inspection.scoring.config.AiProperties;
import com.municipality.inspection.scoring.config.AiProviderType;
import com.municipality.inspection.scoring.provider.dto.InspectionAnalysisRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Primary
@Component
public class ResilientInspectionAnalysisProvider
        implements InspectionAnalysisProvider {

    private static final Logger LOGGER = LoggerFactory.getLogger(
            ResilientInspectionAnalysisProvider.class
    );

    private final AiProperties properties;
    private final OpenAiInspectionAnalysisProvider openAiProvider;
    private final OpenRouterInspectionAnalysisProvider openRouterProvider;
    private final DeterministicInspectionAnalysisProvider deterministicProvider;

    public ResilientInspectionAnalysisProvider(
            AiProperties properties,
            OpenAiInspectionAnalysisProvider openAiProvider,
            OpenRouterInspectionAnalysisProvider openRouterProvider,
            DeterministicInspectionAnalysisProvider deterministicProvider) {
        this.properties = properties;
        this.openAiProvider = openAiProvider;
        this.openRouterProvider = openRouterProvider;
        this.deterministicProvider = deterministicProvider;
    }

    @Override
    public String generateSummary(InspectionAnalysisRequest request) {
        if (properties.apiKey() == null
                || properties.apiKey().isBlank()
                || properties.provider() == AiProviderType.DETERMINISTIC) {
            return deterministicProvider.generateSummary(request);
        }
        try {
            String summary = switch (properties.provider()) {
                case OPENAI -> openAiProvider.generateSummary(request);
                case OPENROUTER ->
                        openRouterProvider.generateSummary(request);
                case DETERMINISTIC ->
                        deterministicProvider.generateSummary(request);
            };
            return limit(summary);
        } catch (RuntimeException exception) {
            LOGGER.warn(
                    "AI özeti üretilemedi; deterministic fallback kullanılıyor: {}",
                    exception.getClass().getSimpleName()
            );
            return deterministicProvider.generateSummary(request);
        }
    }

    private String limit(String summary) {
        if (summary == null || summary.isBlank()) {
            throw new IllegalStateException("AI sağlayıcısı boş özet döndürdü");
        }
        String normalized = summary.trim();
        return normalized.length() <= 1000
                ? normalized
                : normalized.substring(0, 1000);
    }
}
