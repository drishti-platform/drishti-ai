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

import com.ash.drishtiplatform.ai.api.llm.ChatCompletion;
import com.ash.drishtiplatform.ai.api.llm.ChatCompletionChunk;
import com.ash.drishtiplatform.ai.api.llm.ChatCompletionRequest;
import com.ash.drishtiplatform.ai.api.llm.EmbeddingsRequest;
import com.ash.drishtiplatform.ai.api.llm.EmbeddingsResponse;
import com.ash.drishtiplatform.ai.api.llm.LLMFactory;
import com.ash.drishtiplatform.ai.api.llm.LLMModel;
import com.ash.drishtiplatform.ai.api.llm.LLMProvider;
import com.ash.drishtiplatform.tools.concurrent.RetryBoard;
import com.ash.drishtiplatform.tools.concurrent.RetryPolicy;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Flow;

/** The "AI off" runtime: empty registries, calls that fail with "AI not configured". Used when no Drishti AI jar is on the class path. */
final class AiOff {

    private static final String WHY = "AI is not configured: the Drishti AI add-on is not installed";

    private AiOff() {}

    static LlmException off() {
        return new LlmException(LlmException.Kind.NOT_FOUND, WHY);
    }

    static AiRuntime runtime() {
        return new Runtime();
    }

    private static final class Runtime implements AiRuntime {
        private final Llm llm = new Llm();
        private final Mcp mcp = new Mcp();
        private final LlmGateway gateway = new Gateway(llm);
        private final McpGateway mcpGateway = new McpGw(mcp);

        @Override public LlmRegistry llm() { return llm; }
        @Override public LlmGateway gateway() { return gateway; }
        @Override public McpRegistry mcp() { return mcp; }
        @Override public McpGateway mcpGateway() { return mcpGateway; }
        @Override public boolean installed() { return false; }
        @Override public void close() {}
    }

    private static final class Llm implements LlmRegistry {
        private final RetryBoard retry = new RetryBoard("ai provider", RetryPolicy.defaults());
        @Override public void reload() {}
        @Override public RetryBoard retry() { return retry; }
        @Override public int retryNow() { return 0; }
        @Override public List<String> types() { return List.of(); }
        @Override public List<Entry> entries() { return List.of(); }
        @Override public Map<String, String> fileErrors() { return Map.of(); }
        @Override public Instant loadedAt() { return Instant.EPOCH; }
        @Override public Optional<Entry> provider(String name) { return Optional.empty(); }
        @Override public List<ModelInfo> models() { return List.of(); }
        @Override public Resolved chat(String ref) { throw off(); }
        @Override public Optional<EmbeddingModel> embedding(String ref) { return Optional.empty(); }
        @Override public void record(Entry entry, boolean ok, String error) {}
        @Override public Health health(Entry e) { return new Health(Status.OFF, WHY, null, null, 0, 0); }
        @Override public void close() {}
    }

    private static final class Mcp implements McpRegistry {
        private final RetryBoard retry = new RetryBoard("mcp server", RetryPolicy.defaults());
        @Override public void reload() {}
        @Override public RetryBoard retry() { return retry; }
        @Override public int retryNow() { return 0; }
        @Override public List<Entry> entries() { return List.of(); }
        @Override public Map<String, String> fileErrors() { return Map.of(); }
        @Override public Optional<Entry> server(String name) { return Optional.empty(); }
        @Override public void record(Entry e, boolean ok, String error) {}
        @Override public Health health(Entry e) { return new Health(LlmRegistry.Status.OFF, WHY, null, null, 0, 0); }
        @Override public void close() {}
    }

    private record Gateway(Llm registry) implements LlmGateway {
        @Override public ChatResponse chat(CallContext ctx, ChatRequest request) { throw off(); }
        @Override public LLMFactory factory(Duration timeout) { return new Factory(this); }
        @Override public LlmGateway withPolicy(LlmPolicy policy) { return this; }
    }

    private record McpGw(Mcp registry) implements McpGateway {
        @Override public List<McpTypes.Tool> tools(CallContext ctx, String server) { throw off(); }
        @Override public McpTypes.Result callTool(CallContext ctx, String server, String tool, Map<String, Object> args) { throw off(); }
        @Override public String readResource(CallContext ctx, String server, String uri) { throw off(); }
    }

    private record Factory(LlmGateway gateway) implements LLMFactory {
        @Override public LLMModel model(String name, String kind, CallContext context) { throw off(); }
        @Override public Optional<LLMProvider> provider(String name) { return Optional.empty(); }
        @Override public List<String> providerNames() { return List.of(); }
        @Override public ChatCompletion chatCompletionsCreate(ChatCompletionRequest request) { throw off(); }
        @Override public Iterator<ChatCompletionChunk> chatCompletionsStream(ChatCompletionRequest request) { throw off(); }
        @Override public Flow.Publisher<ChatCompletionChunk> achatCompletionsStream(ChatCompletionRequest request) { throw off(); }
        @Override public EmbeddingsResponse embeddingsCreate(EmbeddingsRequest request) { throw off(); }
    }
}
