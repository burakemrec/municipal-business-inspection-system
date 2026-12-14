package com.municipality.inspection.scoring.provider;

import com.municipality.inspection.scoring.config.AiProperties;
import com.municipality.inspection.scoring.config.AiProviderType;
import com.municipality.inspection.scoring.provider.dto.InspectionAnalysisItem;
import com.municipality.inspection.scoring.provider.dto.InspectionAnalysisRequest;
import com.municipality.inspection.inspection.entity.ResultStatus;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenRouterInspectionAnalysisProviderTests {

    @Test
    void shouldSendInspectionAndReadOpenRouterSummary() {
        AiProperties properties = new AiProperties(
                AiProviderType.OPENROUTER,
                "test-only-key",
                "https://openrouter.ai/api/v1",
                "openrouter/free",
                10
        );
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(properties.baseUrl());
        MockRestServiceServer server = MockRestServiceServer
                .bindTo(builder)
                .build();
        OpenRouterInspectionAnalysisProvider provider =
                new OpenRouterInspectionAnalysisProvider(
                        properties,
                        builder.build()
                );

        server.expect(requestTo(
                        "https://openrouter.ai/api/v1/chat/completions"
                ))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(
                        "Authorization",
                        "Bearer test-only-key"
                ))
                .andExpect(jsonPath("$.model")
                        .value("openrouter/free"))
                .andExpect(jsonPath("$.messages[1].content")
                        .value(org.hamcrest.Matchers.containsString(
                                "Mavi Kafe"
                        )))
                .andRespond(withSuccess(
                        """
                                {
                                  "choices": [
                                    {
                                      "message": {
                                        "content": "Denetim sonucu genel olarak uygundur."
                                      }
                                    }
                                  ]
                                }
                                """,
                        MediaType.APPLICATION_JSON
                ));

        String summary = provider.generateSummary(
                new InspectionAnalysisRequest(
                        "Mavi Kafe",
                        new BigDecimal("8.00"),
                        List.of(new InspectionAnalysisItem(
                                "Hijyen",
                                ResultStatus.COMPLIANT,
                                "Alan temiz görüldü"
                        ))
                )
        );

        assertThat(summary)
                .isEqualTo("Denetim sonucu genel olarak uygundur.");
        server.verify();
    }
}
