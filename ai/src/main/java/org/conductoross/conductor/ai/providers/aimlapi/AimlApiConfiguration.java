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
package org.conductoross.conductor.ai.providers.aimlapi;

import java.time.Duration;
import java.util.Objects;

import org.conductoross.conductor.ai.ModelConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Data;
import lombok.NoArgsConstructor;
import okhttp3.OkHttpClient;

/**
 * Configuration for <a href="https://aimlapi.com">AI/ML API</a>, an OpenAI-compatible Chat
 * Completions endpoint that serves models from many vendors (e.g. {@code openai/gpt-4.1-mini},
 * {@code anthropic/claude-sonnet-4.6}, {@code google/gemini-2.5-flash}).
 */
@Data
@NoArgsConstructor
@Component
@ConfigurationProperties(prefix = "conductor.ai.aimlapi")
public class AimlApiConfiguration implements ModelConfiguration<AimlApi> {

    public static final String DEFAULT_BASE_URL = "https://api.aimlapi.com/v1";

    private String apiKey;
    private String baseURL;
    private Duration timeout = Duration.ofSeconds(600);

    private OkHttpClient httpClient;

    public AimlApiConfiguration(String apiKey, String baseURL, OkHttpClient httpClient) {
        this.apiKey = apiKey;
        this.baseURL = baseURL;
        this.httpClient = httpClient;
    }

    @Autowired
    @Override
    public void setHttpClient(OkHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public String getBaseURL() {
        return Objects.isNull(baseURL) || baseURL.isBlank() ? DEFAULT_BASE_URL : baseURL;
    }

    @Override
    public AimlApi get() {
        return new AimlApi(this, httpClient);
    }
}
