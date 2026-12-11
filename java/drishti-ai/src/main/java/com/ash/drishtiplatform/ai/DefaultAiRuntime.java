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

import com.ash.drishtiplatform.ai.api.AiRuntime;
import com.ash.drishtiplatform.ai.api.LlmGateway;
import com.ash.drishtiplatform.ai.api.LlmPolicy;
import com.ash.drishtiplatform.ai.api.LlmRegistry;
import com.ash.drishtiplatform.ai.api.McpGateway;
import com.ash.drishtiplatform.ai.api.McpRegistry;
import com.ash.drishtiplatform.ai.api.ProviderConfig;
import com.ash.drishtiplatform.tools.concurrent.RetryPolicy;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Drishti AI implementation of {@link AiRuntime}: provider and MCP registries read from the two folders (only while {@code enabled}), the policy
 * with masking and audit, and the two gateways. The wiring the framework server used to do itself, in one place.
 */
public final class DefaultAiRuntime implements AiRuntime {

    /** Found by {@link java.util.ServiceLoader}. */
    public static final class Factory implements AiRuntime.Factory {
        @Override
        public AiRuntime create(Settings s) {
            return new DefaultAiRuntime(s);
        }
    }

    private final DefaultLlmRegistry llm;
    private final LlmGateway gateway;
    private final DefaultMcpRegistry mcp;
    private final McpGateway mcpGateway;

    DefaultAiRuntime(Settings s) {
        this.llm = new DefaultLlmRegistry(ProviderFactories.discover(s.extraProviders()), () -> {
            List<ProviderConfig> all = new ArrayList<>();
            Map<String, String> errors = new HashMap<>();
            if (s.enabled()) {
                ProviderConfigLoader.Loaded l = ProviderConfigLoader.load(s.providerDir(), s.properties()::apply);
                errors.putAll(l.errors());
                all.addAll(l.providers());
            }
            return new ProviderConfigLoader.Loaded(all, errors);
        }, s.defaultModel(), RetryPolicy.of("drishti.retry", s.properties()::apply, "ai"));
        this.llm.reload();
        LlmPolicy policy = new DefaultLlmPolicy(s.policy(), new PromptMasker(s.redactedFields(), s.policy().maskPatterns()), s.llmAudit(), Clock.systemUTC());
        this.gateway = new DefaultLlmGateway(llm, policy);
        this.mcp = new DefaultMcpRegistry(DefaultMcpRegistry.discover(s.extraMcpClients()), () -> s.mcpEnabled() && s.enabled()
                ? McpServerConfigLoader.load(s.mcpDir(), s.properties()::apply) : new McpServerConfigLoader.Loaded(List.of(), Map.of()),
                RetryPolicy.of("drishti.retry", s.properties()::apply, "mcp"));
        this.mcp.reload();
        this.mcpGateway = new DefaultMcpGateway(mcp, s.mcpSettings(), new PromptMasker(s.redactedFields(), s.policy().maskPatterns()), s.mcpAudit());
    }

    @Override public LlmRegistry llm() { return llm; }

    @Override public LlmGateway gateway() { return gateway; }

    @Override public McpRegistry mcp() { return mcp; }

    @Override public McpGateway mcpGateway() { return mcpGateway; }

    @Override public boolean installed() { return true; }

    @Override
    public void close() {
        llm.close();
        mcp.close();
    }
}
