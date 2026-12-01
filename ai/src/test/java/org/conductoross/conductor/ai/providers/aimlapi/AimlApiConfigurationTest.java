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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AimlApiConfigurationTest {

    @Test
    void testDefaultBaseURL() {
        AimlApiConfiguration config = new AimlApiConfiguration();
        assertEquals("https://api.aimlapi.com/v1", config.getBaseURL());
    }

    @Test
    void testBlankBaseURLFallsBackToDefault() {
        AimlApiConfiguration config = new AimlApiConfiguration();
        config.setBaseURL("  ");
        assertEquals("https://api.aimlapi.com/v1", config.getBaseURL());
    }

    @Test
    void testCustomBaseURL() {
        AimlApiConfiguration config = new AimlApiConfiguration();
        config.setBaseURL("https://proxy.example.com/v1");
        assertEquals("https://proxy.example.com/v1", config.getBaseURL());
    }

    @Test
    void testGetCreatesAimlApiInstance() {
        AimlApiConfiguration config = new AimlApiConfiguration();
        config.setApiKey("test-key");

        AimlApi result = config.get();

        assertNotNull(result);
        assertEquals("aimlapi", result.getModelProvider());
    }

    @Test
    void testConstructorWithParameters() {
        AimlApiConfiguration config =
                new AimlApiConfiguration("api-key", "https://proxy.example.com/v1", null);

        assertEquals("api-key", config.getApiKey());
        assertEquals("https://proxy.example.com/v1", config.getBaseURL());
    }
}
