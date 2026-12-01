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

import java.util.ArrayList;
import java.util.List;

import org.conductoross.conductor.ai.http.AIHttpClients;
import org.conductoross.conductor.ai.model.ChatCompletion;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

import static org.junit.jupiter.api.Assertions.*;

/** Offline tests: the HTTP layer is either intercepted or served by a local MockWebServer. */
class AimlApiTest {

    private static final String COMPLETION_JSON =
            """
            {"id":"cmpl-1","object":"chat.completion","model":"openai/gpt-4.1-mini",
             "choices":[{"index":0,"message":{"role":"assistant","content":"pong"},
             "finish_reason":"stop"}],
             "usage":{"prompt_tokens":3,"completion_tokens":1,"total_tokens":4}}
            """;

    private static ChatCompletion input() {
        ChatCompletion input = new ChatCompletion();
        input.setModel("openai/gpt-4.1-mini");
        input.setMaxTokens(16);
        return input;
    }

    private static ChatResponse call(AimlApi aimlApi) {
        return aimlApi.getChatModel()
                .call(
                        new Prompt(
                                List.of(new UserMessage("ping")), aimlApi.getChatOptions(input())));
    }

    @Test
    void providerNameIsAimlapi() {
        AimlApi aimlApi = new AimlApiConfiguration("k", null, new OkHttpClient()).get();
        assertEquals("aimlapi", aimlApi.getModelProvider());
        assertThrows(UnsupportedOperationException.class, aimlApi::getImageModel);
        assertThrows(UnsupportedOperationException.class, () -> aimlApi.generateEmbeddings(null));
    }

    @Test
    void defaultConfigSendsBearerKeyToApiAimlapiComChatCompletions() {
        List<Request> seen = new ArrayList<>();
        OkHttpClient client =
                new OkHttpClient.Builder()
                        .addInterceptor(
                                chain -> {
                                    seen.add(chain.request());
                                    return new Response.Builder()
                                            .request(chain.request())
                                            .protocol(Protocol.HTTP_1_1)
                                            .code(200)
                                            .message("OK")
                                            .body(
                                                    ResponseBody.create(
                                                            COMPLETION_JSON,
                                                            MediaType.get("application/json")))
                                            .build();
                                })
                        .build();

        AimlApi aimlApi = new AimlApi(new AimlApiConfiguration("test-key", null, client), client);
        ChatResponse response = call(aimlApi);

        assertEquals("pong", response.getResult().getOutput().getText());
        assertEquals(1, seen.size());
        Request sent = seen.get(0);
        assertEquals("https", sent.url().scheme());
        assertEquals("api.aimlapi.com", sent.url().host());
        assertEquals("/v1/chat/completions", sent.url().encodedPath());
        assertEquals("Bearer test-key", sent.header("Authorization"));
    }

    @Test
    void keyIsNotForwardedWhenRedirectedToAnotherHost() throws Exception {
        try (MockWebServer apiHost = new MockWebServer();
                MockWebServer foreignHost = new MockWebServer()) {
            foreignHost.enqueue(
                    new MockResponse()
                            .setHeader("Content-Type", "application/json")
                            .setBody(COMPLETION_JSON));
            foreignHost.start();
            apiHost.start();
            // Same machine, different host name: 127.0.0.1 vs localhost.
            String foreignUrl =
                    "http://localhost:" + foreignHost.getPort() + "/v1/chat/completions";
            apiHost.enqueue(
                    new MockResponse().setResponseCode(307).setHeader("Location", foreignUrl));

            String baseUrl = "http://127.0.0.1:" + apiHost.getPort() + "/v1";
            AimlApi aimlApi =
                    new AimlApi(
                            new AimlApiConfiguration("test-key", baseUrl, null),
                            AIHttpClients.defaultClient());
            call(aimlApi);

            RecordedRequest first = apiHost.takeRequest();
            assertEquals("Bearer test-key", first.getHeader("Authorization"));
            assertEquals(1, foreignHost.getRequestCount());
            RecordedRequest redirected = foreignHost.takeRequest();
            assertNull(
                    redirected.getHeader("Authorization"),
                    "API key must not follow a redirect to a different host");
        }
    }
}
