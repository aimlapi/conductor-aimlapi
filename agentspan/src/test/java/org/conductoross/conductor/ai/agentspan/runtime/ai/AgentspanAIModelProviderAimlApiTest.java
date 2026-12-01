/*
 * Copyright 2025 Conductor Authors.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on
 * an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations under the License.
 */
package org.conductoross.conductor.ai.agentspan.runtime.ai;

import java.util.List;
import java.util.Map;

import org.conductoross.conductor.ai.AIModel;
import org.conductoross.conductor.ai.agentspan.runtime.credentials.CredentialResolutionService;
import org.conductoross.conductor.ai.model.LLMWorkerInput;
import org.conductoross.conductor.ai.providers.aimlapi.AimlApi;
import org.conductoross.conductor.ai.providers.aimlapi.AimlApiConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

import com.netflix.conductor.core.secrets.NoopSecretsDAO;

import okhttp3.OkHttpClient;

import static org.assertj.core.api.Assertions.assertThat;

/** The {@code aimlapi} provider resolves its key and base URL from AIMLAPI_* env variables. */
class AgentspanAIModelProviderAimlApiTest {

    private static AgentspanAIModelProvider providerWithEnv(Map<String, String> env) {
        return new AgentspanAIModelProvider(
                List.of(),
                new StandardEnvironment(),
                new OkHttpClient(),
                new CredentialResolutionService(new NoopSecretsDAO())) {
            @Override
            protected String getSystemEnv(String name) {
                return env.get(name);
            }
        };
    }

    private static LLMWorkerInput aimlapiInput() {
        LLMWorkerInput input = new LLMWorkerInput();
        input.setLlmProvider("aimlapi");
        input.setModel("openai/gpt-4.1-mini");
        return input;
    }

    @Test
    void aimlapiModelIsBuiltFromEnvKeyAndBaseUrl() {
        AgentspanAIModelProvider provider =
                providerWithEnv(
                        Map.of(
                                "AIMLAPI_API_KEY", "test-key",
                                "AIMLAPI_BASE_URL", "https://api.aimlapi.com/v1"));

        AIModel model = provider.getModel(aimlapiInput());

        assertThat(model).isInstanceOf(AimlApi.class);
        AimlApiConfiguration config =
                (AimlApiConfiguration) ReflectionTestUtils.getField(model, "config");
        assertThat(config.getApiKey()).isEqualTo("test-key");
        assertThat(config.getBaseURL()).isEqualTo("https://api.aimlapi.com/v1");
        assertThat(provider.resolveConfiguredBaseUrl("aimlapi"))
                .isEqualTo("https://api.aimlapi.com/v1");
    }

    @Test
    void otherProvidersDoNotPickUpTheAimlapiKey() {
        AgentspanAIModelProvider provider =
                providerWithEnv(
                        Map.of(
                                "AIMLAPI_API_KEY", "test-key",
                                "AIMLAPI_BASE_URL", "https://api.aimlapi.com/v1"));

        assertThat(provider.resolveConfiguredBaseUrl("openai")).isNull();
        assertThat(provider.isProviderConfigured("openai")).isFalse();
    }
}
