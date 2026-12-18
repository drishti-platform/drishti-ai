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
package com.ash.drishtiplatform.ai.api;

import java.time.Duration;
import java.util.List;

/**
 * A chat call, independent of any provider. {@code model} is a logical name ({@code provider/model} or a unique model name;
 * null = the registry default); null numbers mean the model's configured defaults.
 *
 * @param system the fixed instructions (also accepted as a {@code SYSTEM} message)
 * @param messages the conversation, oldest first
 * @param tools functions the model may ask for (needs the TOOL_CALLS capability)
 * @param jsonMode ask for a JSON object answer (needs the JSON_MODE capability)
 * @param responseSchema a JSON Schema (as JSON text) the answer must follow; null = none (needs the JSON_SCHEMA capability; wins over jsonMode)
 * @param seed a sampling seed for repeatable answers; null = the provider's default (providers that have no seed ignore it)
 * @param timeout how long to wait for the whole answer; null = the provider's configured timeout
 */
public record ChatRequest(String model, String system, List<ChatMessage> messages, List<ToolSpec> tools, Double temperature,
        Integer maxTokens, boolean jsonMode, String responseSchema, Integer seed, Duration timeout) {

    public ChatRequest {
        system = system == null ? "" : system;
        messages = messages == null ? List.of() : List.copyOf(messages);
        tools = tools == null ? List.of() : List.copyOf(tools);
    }

    /** A system instruction and one user turn. */
    public static ChatRequest of(String model, String system, String user, Integer maxTokens, Duration timeout) {
        return new ChatRequest(model, system, List.of(ChatMessage.user(user)), List.of(), null, maxTokens, false, null, null, timeout);
    }

    public ChatRequest withModel(String m) {
        return new ChatRequest(m, system, messages, tools, temperature, maxTokens, jsonMode, responseSchema, seed, timeout);
    }

    public ChatRequest withText(String newSystem, List<ChatMessage> newMessages) {
        return new ChatRequest(model, newSystem, newMessages, tools, temperature, maxTokens, jsonMode, responseSchema, seed, timeout);
    }

    /** The same request asking for an answer that follows this JSON Schema (JSON text). */
    public ChatRequest withResponseSchema(String schema) {
        return new ChatRequest(model, system, messages, tools, temperature, maxTokens, jsonMode, schema, seed, timeout);
    }

    public ChatRequest withSeed(Integer s) {
        return new ChatRequest(model, system, messages, tools, temperature, maxTokens, jsonMode, responseSchema, s, timeout);
    }

    /** All text the prompt carries, for size decisions. */
    public int promptChars() {
        int n = system.length();
        for (ChatMessage m : messages) {
            n += m.content().length();
        }
        return n;
    }
}
