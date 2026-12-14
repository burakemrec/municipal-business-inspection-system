package com.municipality.inspection.scoring.provider;

import com.municipality.inspection.scoring.config.AiProperties;
import com.municipality.inspection.scoring.config.AiProviderType;
import com.municipality.inspection.scoring.provider.dto.InspectionAnalysisRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
class ResilientInspectionAnalysisProviderTests {

    @Test
    void shouldUseDeterministicProviderByDefault() {
        AiProperties properties = properties(AiProviderType.DETERMINISTIC, "");
        OpenAiInspectionAnalysisProvider openAi = openAiProvider(
                properties,
                false
        );
        ResilientInspectionAnalysisProvider provider = provider(
                properties,
                openAi,
                openRouterProvider(properties, false)
        );

        assertThat(provider.generateSummary(request()))
                .contains("Mavi Kafe")
                .contains("8.00/10");
    }

    @Test
    void shouldFallbackWhenOpenAiCallFails() {
        AiProperties properties = properties(
                AiProviderType.OPENAI,
                "test-only-key"
        );
        OpenAiInspectionAnalysisProvider openAi = openAiProvider(
                properties,
                true
        );
        ResilientInspectionAnalysisProvider provider = provider(
                properties,
                openAi,
                openRouterProvider(properties, false)
        );

        assertThat(provider.generateSummary(request()))
                .contains("Mavi Kafe")
                .contains("Uygun kriter: 0");
    }

    @Test
    void shouldUseOpenRouterWhenItIsConfigured() {
        AiProperties properties = properties(
                AiProviderType.OPENROUTER,
                "test-only-key"
        );
        ResilientInspectionAnalysisProvider provider = provider(
                properties,
                openAiProvider(properties, false),
                openRouterProvider(properties, false)
        );

        assertThat(provider.generateSummary(request()))
                .isEqualTo("OpenRouter tarafından üretilen özet");
    }

    @Test
    void shouldFallbackWhenOpenRouterCallFails() {
        AiProperties properties = properties(
                AiProviderType.OPENROUTER,
                "test-only-key"
        );
        ResilientInspectionAnalysisProvider provider = provider(
                properties,
                openAiProvider(properties, false),
                openRouterProvider(properties, true)
        );

        assertThat(provider.generateSummary(request()))
                .contains("Mavi Kafe")
                .contains("Uygun kriter: 0");
    }

    private OpenAiInspectionAnalysisProvider openAiProvider(
            AiProperties properties,
            boolean fail) {
        return new OpenAiInspectionAnalysisProvider(properties) {
            @Override
            public String generateSummary(InspectionAnalysisRequest request) {
                if (fail) {
                    throw new IllegalStateException("provider unavailable");
                }
                return "Harici sağlayıcı çağrılmamalı";
            }
        };
    }

    private ResilientInspectionAnalysisProvider provider(
            AiProperties properties,
            OpenAiInspectionAnalysisProvider openAi,
            OpenRouterInspectionAnalysisProvider openRouter) {
        return new ResilientInspectionAnalysisProvider(
                properties,
                openAi,
                openRouter,
                new DeterministicInspectionAnalysisProvider()
        );
    }

    private OpenRouterInspectionAnalysisProvider openRouterProvider(
            AiProperties properties,
            boolean fail) {
        return new OpenRouterInspectionAnalysisProvider(properties) {
            @Override
            public String generateSummary(InspectionAnalysisRequest request) {
                if (fail) {
                    throw new IllegalStateException("provider unavailable");
                }
                return "OpenRouter tarafından üretilen özet";
            }
        };
    }

    private AiProperties properties(
            AiProviderType type,
            String apiKey) {
        return new AiProperties(
                type,
                apiKey,
                "https://openrouter.ai/api/v1",
                "openrouter/free",
                10
        );
    }

    private InspectionAnalysisRequest request() {
        return new InspectionAnalysisRequest(
                "Mavi Kafe",
                new BigDecimal("8.00"),
                List.of()
        );
    }
}
