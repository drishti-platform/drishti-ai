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

/** The providers and models by logical name, and how each is doing; reloadable. The implementation lives in Drishti AI. */
public interface LlmRegistry extends AutoCloseable {

    /** Provider health as the registry knows it: from configuration and from the calls it has seen (no probe is sent). */
    public enum Status { OFF, ERROR, UNKNOWN, UP, DOWN }

    public record Health(Status status, String detail, Instant lastOk, Instant lastFailure, long calls, long failures) {}

    /** A provider in the registry. */
    public record Entry(ProviderConfig config, LlmProvider provider, String error, CallTally state) {
        public boolean usable() {
            return provider != null && config.enabled();
        }
    }

    /** A chat model picked by name. */
    public record Resolved(Entry entry, LlmModel model) {
        public ModelInfo info() {
            return model.info();
        }
    }

    /** Reads the provider source again and swaps the new providers in; a failing file is listed with its reason. */
    void reload();

    /** Retry state of the providers that could not be built. */
    RetryBoard retry();

    int retryNow();

    List<String> types();

    List<Entry> entries();

    Map<String, String> fileErrors();

    Instant loadedAt();

    Optional<Entry> provider(String name);

    List<ModelInfo> models();

    Resolved chat(String ref);

    Optional<EmbeddingModel> embedding(String ref);

    void record(Entry entry, boolean ok, String error);

    Health health(Entry e);

    @Override
    void close();
}
