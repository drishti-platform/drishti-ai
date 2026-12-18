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

/** The Ollama provider sends the schema in format (and the seed in options); with no schema it keeps format json. */
@Tag("kernel")
class OllamaProviderSchemaTest {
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

    private static final String OK = "{\"model\":\"q\",\"message\":{\"role\":\"assistant\",\"content\":\"{}\"},\"done_reason\":\"stop\",\"prompt_eval_count\":3,\"eval_count\":2}";

    @Test
    void theSchemaGoesInFormatAndTheSeedInOptions() throws Exception {
        try (StubServer s = new StubServer(x -> new String[] {"200", "application/json", OK})) {
            Files.writeString(dir.resolve("o.yaml"), "type: ollama\nbase-url: " + s.url() + "\ndefault-model: q\nmodels:\n  - name: q\n    capabilities: [chat]\n");
            ask(gateway(), ChatRequest.of(null, "", "q", 50, Duration.ofSeconds(10)).withResponseSchema(SCHEMA).withSeed(42));
            JsonNode b = new ObjectMapper().readTree(s.seen.get(0).body());
            assertThat(s.seen.get(0).path()).isEqualTo("/api/chat");
            assertThat(b.get("format")).isEqualTo(new ObjectMapper().readTree(SCHEMA));
            assertThat(b.get("options").get("seed").asInt()).isEqualTo(42);
        }
    }

    @Test
    void withoutASchemaTheJsonModeKeepsItsOldWireForm() throws Exception {
        try (StubServer s = new StubServer(x -> new String[] {"200", "application/json", OK})) {
            Files.writeString(dir.resolve("o.yaml"), "type: ollama\nbase-url: " + s.url() + "\nmodels:\n  - name: q\n");
            ChatRequest j = new ChatRequest(null, "", List.of(com.ash.drishtiplatform.ai.api.ChatMessage.user("q")), List.of(), null, 50, true, null, null, Duration.ofSeconds(10));
            ask(gateway(), j);
            JsonNode b = new ObjectMapper().readTree(s.seen.get(0).body());
            assertThat(b.get("format").asText()).isEqualTo("json");
            assertThat(b.get("options").has("seed")).isFalse();
        }
    }
}
