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
package com.ash.drishtiplatform.ai.api.llm;

import com.ash.drishtiplatform.ai.api.CallContext;
import com.ash.drishtiplatform.ai.api.LlmGateway;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Flow;

/**
 * The one door application code uses: {@link #model} hands out governed models (policy applied), {@link #provider} the configured providers.
 * Mirrors {@code LLMFactory} in {@code core/ai/llm/factory.py}, whose passthrough methods are here too, for the default model.
 */
public interface LLMFactory {

    LlmGateway gateway();

    /** A governed model by {@code provider/model}, a model name only one provider has, or (blank or {@code default}) the layer's default; {@code kind} is chat or embedding. */
    LLMModel model(String name, String kind, CallContext context);

    /** A configured provider, as an {@link LLMProvider} (usable ones only). */
    Optional<LLMProvider> provider(String name);

    List<String> providerNames();

    ChatCompletion chatCompletionsCreate(ChatCompletionRequest request);

    Iterator<ChatCompletionChunk> chatCompletionsStream(ChatCompletionRequest request);

    Flow.Publisher<ChatCompletionChunk> achatCompletionsStream(ChatCompletionRequest request);

    EmbeddingsResponse embeddingsCreate(EmbeddingsRequest request);
}
