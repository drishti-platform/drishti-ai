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

import static org.assertj.core.api.Assertions.assertThat;

import com.ash.drishtiplatform.ai.api.Capability;
import com.ash.drishtiplatform.ai.api.ProviderConfig;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** The catalogue grants JSON_SCHEMA only where it lists json-schema: the Qwen3 models Sutra uses (Ollama format schema), not the others. */
@Tag("kernel")
class LlmCatalogSchemaTest {
    private static ProviderConfig.ModelConfig model(List<ProviderConfig.ModelConfig> all, String id) {
        return all.stream().filter(m -> m.id().equals(id)).findFirst().orElseThrow();
    }

    @Test
    void qwen3EightAndFourBCarryJsonSchemaAndAModelWithoutTheFlagDoesNot() {
        List<ProviderConfig.ModelConfig> ollama = LlmCatalog.models("ollama");
        assertThat(model(ollama, "qwen3:8b").capabilities()).contains(Capability.JSON_SCHEMA);
        assertThat(model(ollama, "qwen3:4b").capabilities()).contains(Capability.JSON_SCHEMA);
        assertThat(model(ollama, "llama3.3").capabilities()).doesNotContain(Capability.JSON_SCHEMA);
    }
}
