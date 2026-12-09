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

import com.ash.drishtiplatform.ai.api.llm.LLMFactory;
import java.time.Duration;

/** The one entry for a model call: policy before, provider, policy after, tally. The implementation lives in Drishti AI. */
public interface LlmGateway {

    LlmRegistry registry();

    ChatResponse chat(CallContext ctx, ChatRequest request) throws LlmException;

    /** The canonical door over this gateway: governed models with the policy applied; {@code timeout} may be null. */
    LLMFactory factory(Duration timeout);

    /** A gateway over the same registry with another policy (a feature that audits or limits in its own way; a test that captures requests). */
    LlmGateway withPolicy(LlmPolicy policy);
}
