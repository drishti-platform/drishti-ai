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
package com.ash.drishtiplatform.ai.llm;

import static org.assertj.core.api.Assertions.assertThat;

import com.ash.drishtiplatform.ai.api.ChatRequest;
import com.ash.drishtiplatform.ai.api.llm.Canonical.ChatMessage;
import com.ash.drishtiplatform.ai.api.llm.Canonical.ResponseFormat;
import com.ash.drishtiplatform.ai.api.llm.ChatCompletionRequest;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** The OpenAI-shaped request's response format on the canonical request: a schema asks for json-schema only (it wins over JSON mode), json_object for json-mode. */
@Tag("kernel")
class ConvertResponseFormatTest {

    private static ChatRequest of(ResponseFormat f) {
        return Convert.toLegacy(ChatCompletionRequest.coerce(Map.of("messages", List.of(ChatMessage.user("q")), "responseFormat", f, "seed", 7)), "m", Duration.ofSeconds(5));
    }

    @Test
    void aSchemaIsNotJsonModeAndJsonObjectIs() {
        ChatRequest schema = of(new ResponseFormat("json_schema", "{\"type\":\"object\"}"));
        assertThat(schema.responseSchema()).isEqualTo("{\"type\":\"object\"}");
        assertThat(schema.jsonMode()).as("a model with json-schema and no json-mode can answer it").isFalse();
        assertThat(schema.seed()).isEqualTo(7);
        ChatRequest object = of(new ResponseFormat("json_object", null));
        assertThat(object.jsonMode()).isTrue();
        assertThat(object.responseSchema()).isNull();
        ChatRequest noSchema = of(new ResponseFormat("json_schema", null));
        assertThat(noSchema.jsonMode()).as("a schema type with no schema is JSON mode, as before").isTrue();
        assertThat(of(new ResponseFormat("text", null)).jsonMode()).isFalse();
    }
}
