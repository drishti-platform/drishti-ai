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

import java.nio.file.Path;
import java.util.List;
import java.util.ServiceLoader;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The AI layer as a host sees it: the registries and gateways, built from {@link Settings}. The implementation is the Drishti AI jar, found by
 * {@link ServiceLoader} ({@link Factory}); with no such jar on the class path {@link #open} answers an "AI off" runtime whose registries are empty
 * and whose calls fail with {@link LlmException.Kind#NOT_FOUND} ("AI not configured"). AI is optional: a host never fails to wire without it.
 */
public interface AiRuntime extends AutoCloseable {

    /**
     * What the host hands over.
     *
     * @param enabled the AI switch ({@code drishti.ai.enabled}); off reads no provider or MCP file
     * @param providerDir the folder of provider files
     * @param defaultModel the layer's default model ({@code provider/model}) or blank
     * @param policy masks, limits, audit switch and feature roles
     * @param redactedFields field names masked in every prompt and tool argument ({@code drishti.security.redact})
     * @param properties reads a property by name (retry schedules, ${NAME} key placeholders); never null
     * @param llmAudit receives one record per model call (never the prompt or the answer)
     * @param mcpEnabled the MCP client switch ({@code drishti.mcp.enabled}); needs {@code enabled} too
     * @param mcpDir the folder of MCP server files
     * @param mcpSettings roles and features per MCP server and tool
     * @param mcpAudit receives one record per tool call
     * @param extraProviders provider factories the host supplies besides those found by ServiceLoader
     * @param extraMcpClients MCP client factories the host supplies besides those found by ServiceLoader
     */
    record Settings(boolean enabled, Path providerDir, String defaultModel, PolicySettings policy, List<String> redactedFields,
            Function<String, String> properties, Consumer<LlmPolicy.AuditRecord> llmAudit, boolean mcpEnabled, Path mcpDir,
            McpGateway.Settings mcpSettings, Consumer<McpGateway.AuditRecord> mcpAudit, List<ProviderFactory> extraProviders,
            List<McpClientFactory> extraMcpClients) {
        public Settings {
            redactedFields = redactedFields == null ? List.of() : List.copyOf(redactedFields);
            properties = properties == null ? k -> null : properties;
            extraProviders = extraProviders == null ? List.of() : List.copyOf(extraProviders);
            extraMcpClients = extraMcpClients == null ? List.of() : List.copyOf(extraMcpClients);
        }
    }

    /** Implemented by the Drishti AI jar and registered in {@code META-INF/services/com.ash.drishtiplatform.ai.api.AiRuntime$Factory}. */
    interface Factory {
        AiRuntime create(Settings settings);
    }

    LlmRegistry llm();

    LlmGateway gateway();

    McpRegistry mcp();

    McpGateway mcpGateway();

    /** False for the "AI off" runtime that stands in when no implementation is on the class path. */
    boolean installed();

    @Override
    void close();

    /** The runtime of the first {@link Factory} found, or the "AI off" runtime when there is none. */
    static AiRuntime open(Settings settings) {
        return ServiceLoader.load(Factory.class).findFirst().map(f -> f.create(settings)).orElseGet(AiOff::runtime);
    }
}
