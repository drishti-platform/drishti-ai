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

import java.util.List;
import java.util.Map;
import java.util.Set;

/** The one door to MCP servers: role and feature policy, masking and audit around every call. The implementation lives in Drishti AI. */
public interface McpGateway {

    public record Settings(Map<String, Set<String>> serverRoles, Map<String, Set<String>> toolRoles, Map<String, Set<String>> serverFeatures,
            Set<String> redactedFields, boolean audit) {
        public Settings {
            serverRoles = serverRoles == null ? Map.of() : Map.copyOf(serverRoles);
            toolRoles = toolRoles == null ? Map.of() : Map.copyOf(toolRoles);
            serverFeatures = serverFeatures == null ? Map.of() : Map.copyOf(serverFeatures);
            redactedFields = redactedFields == null ? Set.of() : Set.copyOf(redactedFields);
        }

        public static Settings defaults() {
            return new Settings(Map.of(), Map.of(), Map.of(), Set.of(), true);
        }
    }

    /** Who called which tool on which server, how big, how it ended. Never the arguments or the result. */
    public record AuditRecord(String user, String feature, String server, String tool, int argChars, int resultChars, String outcome, long millis) {}

    McpRegistry registry();

    /** The tools of a server the caller may use. */
    List<McpTypes.Tool> tools(CallContext ctx, String server);

    McpTypes.Result callTool(CallContext ctx, String server, String tool, Map<String, Object> args);

    String readResource(CallContext ctx, String server, String uri);
}
