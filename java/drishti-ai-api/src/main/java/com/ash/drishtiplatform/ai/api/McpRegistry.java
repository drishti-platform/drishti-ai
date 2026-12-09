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

import com.ash.drishtiplatform.tools.concurrent.RetryBoard;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** MCP servers by logical name, reloaded from the folder like the LLM registry. The implementation lives in Drishti AI. */
public interface McpRegistry extends AutoCloseable {

    /** Counters per server. */
    public record Entry(McpServerConfig config, McpClient client, String error, CallTally state) {
        public boolean usable() {
            return client != null && config.enabled();
        }
    }

    public record Health(LlmRegistry.Status status, String detail, Instant lastOk, Instant lastFailure, long calls, long failures) {}

    void reload();

    RetryBoard retry();

    int retryNow();

    List<Entry> entries();

    Map<String, String> fileErrors();

    Optional<Entry> server(String name);

    void record(Entry e, boolean ok, String error);

    Health health(Entry e);

    @Override
    void close();
}
