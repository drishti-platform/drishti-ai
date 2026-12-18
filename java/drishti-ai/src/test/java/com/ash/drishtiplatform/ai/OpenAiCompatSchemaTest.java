/*
 * Project Drishti · Any data. Any domain. One grammar.
 *
 * Copyright (c) 2026 Ashutosh Sinha <ajsinha@gmail.com>.
 * All rights reserved.
 *
 * PROPRIETARY AND CONFIDENTIAL.
 *
 * This file is the confidential and proprietary property of Ashutosh Sinha.
 * Unauthorised copying, use, modification, distribution or disclosure of this
 * file, via any medium, is strictly prohibited except with the express prior
 * written permission of the copyright holder.
 *
 * See the LICENSE file in the root of this repository for the full terms.
 */
package com.ash.drishtiplatform.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ash.drishtiplatform.ai.api.CallContext;
import com.ash.drishtiplatform.ai.api.ChatRequest;
import com.ash.drishtiplatform.ai.api.ChatResponse;
import com.ash.drishtiplatform.ai.api.LlmException;
import com.ash.drishtiplatform.ai.api.LlmPolicy;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The OpenAI-compatible provider sends response_format json_schema (and seed); json mode stays json_object. */
@Tag("kernel")
class OpenAiCompatSchemaTest {
    static final String SCHEMA = "{\"type\":\"object\",\"properties\":{\"reasoning\":{\"type\":\"string\",\"maxLength\":200},\"id\":{\"enum\":[\"a\",\"b\"]}},\"required\":[\"reasoning\",\"id\"],\"additionalProperties\":false}";
    @TempDir Path dir;

    private DefaultLlmGateway gateway() {
        DefaultLlmRegistry r = new DefaultLlmRegistry(ProviderFactories.discover(List.of()), () -> ProviderConfigLoader.load(dir, k -> null), "");
        r.reload();
        return new DefaultLlmGateway(r, LlmPolicy.none());
    }

    private ChatResponse ask(DefaultLlmGateway gw, ChatRequest req) {
        return gw.chat(new CallContext("a", Set.of(), "t"), req);
    }

    private static final String OK = "{\"id\":\"1\",\"model\":\"x\",\"choices\":[{\"index\":0,\"finish_reason\":\"stop\",\"message\":{\"role\":\"assistant\",\"content\":\"{}\"}}],\"usage\":{\"prompt_tokens\":1,\"completion_tokens\":1,\"total_tokens\":2}}";

    @Test
    void theSchemaGoesInResponseFormatAndTheSeedAtTheTop() throws Exception {
        try (StubServer s = new StubServer(x -> new String[] {"200", "application/json", OK})) {
            Files.writeString(dir.resolve("o.yaml"), "type: openai_compatible\nbase-url: " + s.url() + "\nmodels:\n  - name: m\n    id: x\n");
            ask(gateway(), ChatRequest.of(null, "", "q", 50, Duration.ofSeconds(10)).withResponseSchema(SCHEMA).withSeed(5));
            JsonNode b = new ObjectMapper().readTree(s.seen.get(0).body());
            JsonNode rf = b.get("response_format");
            assertThat(rf.get("type").asText()).isEqualTo("json_schema");
            assertThat(rf.get("json_schema").get("strict").asBoolean()).isTrue();
            assertThat(rf.get("json_schema").get("schema")).isEqualTo(new ObjectMapper().readTree(SCHEMA));
            assertThat(b.get("seed").asInt()).isEqualTo(5);
        }
    }

    @Test
    void jsonModeAloneStaysJsonObjectAndNoSeedIsSent() throws Exception {
        try (StubServer s = new StubServer(x -> new String[] {"200", "application/json", OK})) {
            Files.writeString(dir.resolve("o.yaml"), "type: openai_compatible\nbase-url: " + s.url() + "\nmodels:\n  - name: m\n    id: x\n");
            ask(gateway(), new ChatRequest(null, "", List.of(com.ash.drishtiplatform.ai.api.ChatMessage.user("q")), List.of(), null, 50, true, null, null, Duration.ofSeconds(10)));
            JsonNode b = new ObjectMapper().readTree(s.seen.get(0).body());
            assertThat(b.get("response_format").get("type").asText()).isEqualTo("json_object");
            assertThat(b.has("seed")).isFalse();
        }
    }
}
