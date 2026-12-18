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

/** The request carries a schema and a seed; the mock follows the schema; a model without JSON_SCHEMA refuses it. */
@Tag("kernel")
class ChatRequestSchemaTest {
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

    @Test
    void theSchemaAndTheSeedRideOnTheRequestAndAreKeptByTheWithers() {
        ChatRequest r = ChatRequest.of("m", "s", "q", 10, null).withResponseSchema(SCHEMA).withSeed(7).withModel("x");
        assertThat(r.responseSchema()).isEqualTo(SCHEMA);
        assertThat(r.seed()).isEqualTo(7);
        assertThat(ChatRequest.of("m", "s", "q", 10, null).responseSchema()).isNull();
    }

    @Test
    void theMockAnswersWithJsonThatFollowsTheSchema() throws Exception {
        Files.writeString(dir.resolve("m.yaml"), "type: mock\ndefault-model: m\nmodels:\n  - name: m\n");
        JsonNode j = new ObjectMapper().readTree(ask(gateway(), ChatRequest.of(null, "", "q", 50, null).withResponseSchema(SCHEMA)).text());
        assertThat(j.get("id").asText()).isEqualTo("a");
        assertThat(j.has("reasoning")).isTrue();
        assertThat(j.size()).isEqualTo(2);
    }

    @Test
    void aModelWithoutJsonSchemaRefusesASchema() throws Exception {
        try (StubServer s = new StubServer(x -> new String[] {"200", "application/json", "{}"})) {       // a provider whose wire form has no schema
            Files.writeString(dir.resolve("a.yaml"), "type: anthropic\nbase-url: " + s.url() + "\nmodels:\n  - name: c\n    id: c\n");
            assertThatThrownBy(() -> ask(gateway(), ChatRequest.of(null, "", "q", 5, null).withResponseSchema(SCHEMA)))
                    .isInstanceOf(LlmException.class).hasMessageContaining("json-schema");
            assertThat(s.seen).isEmpty();
        }
    }

    @Test
    void aModelWithItsOwnListHasWhatItListsSoWithoutJsonSchemaASchemaIsRefused() throws Exception {
        try (StubServer s = new StubServer(x -> new String[] {"200", "application/json", "{}"})) {
            Files.writeString(dir.resolve("o.yaml"), "type: ollama\nbase-url: " + s.url()
                    + "\nmodels:\n  - name: q\n    capabilities: [chat, tool-calls]\n");
            assertThatThrownBy(() -> ask(gateway(), ChatRequest.of(null, "", "q", 5, null).withResponseSchema(SCHEMA)))
                    .isInstanceOf(LlmException.class).hasMessageContaining("json-schema");
            assertThat(s.seen).isEmpty();
        }
    }
}
