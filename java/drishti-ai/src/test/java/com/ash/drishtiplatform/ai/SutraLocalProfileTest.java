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
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The local Sutra model's shipped profile (Sutra S3 g): it loads as a provider, it is off as shipped, every model it names holds an answer to a
 * schema, the decoding is fixed (temperature 0), and every model it names is in the weights lock. Only {@code .example} files are shipped.
 */
@Tag("kernel")
class SutraLocalProfileTest {
    private static final ObjectMapper YAML = new ObjectMapper(new YAMLFactory());

    @TempDir
    Path dir;

    private static Path configAi() {
        for (Path p = Path.of("").toAbsolutePath(); p != null; p = p.getParent()) {
            if (Files.isRegularFile(p.resolve("config/ai/sutra-local.yaml.example"))) {
                return p.resolve("config/ai");
            }
        }
        throw new AssertionError("config/ai/sutra-local.yaml.example not found above " + Path.of("").toAbsolutePath());
    }

    @Test
    void theShippedProfileLoadsOffWithSchemaModelsAtTemperatureZeroAndEachModelIsLocked() throws Exception {
        Path ai = configAi();
        Files.copy(ai.resolve("sutra-local.yaml.example"), dir.resolve("sutra-local.yaml"));
        ProviderConfigLoader.Loaded got = ProviderConfigLoader.load(dir, k -> null);
        assertThat(got.errors()).isEmpty();
        ProviderConfig c = got.providers().get(0);
        assertThat(c.name()).isEqualTo("sutra-local");
        assertThat(c.enabled()).isFalse();
        assertThat(c.models()).hasSize(2).allSatisfy(m -> {
            assertThat(m.capabilities()).contains(Capability.CHAT, Capability.JSON_SCHEMA);
            assertThat(m.temperature()).isEqualTo(0.0);
        });
        assertThat(c.defaultModel()).isEqualTo("sutra-gpu");
        assertThat(c.settings()).containsEntry("think", "false");

        JsonNode lock = YAML.readTree(Files.readString(ai.resolve("sutra-local.weights.lock")));
        Map<String, String> locked = new java.util.HashMap<>();
        lock.path("weights").forEach(w -> locked.put(w.path("id").asText(), w.path("profile-model").asText()));
        c.models().forEach(m -> assertThat(locked).containsEntry(m.id(), m.name()));
        lock.path("weights").forEach(w -> assertThat(w.path("licence").asText()).isNotBlank());
    }

    @Test
    void onlyExampleFilesAreShippedInConfigAi() throws Exception {
        try (var s = Files.list(configAi())) {
            assertThat(s.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".yaml") || n.endsWith(".yml"))).isEmpty();
        }
    }
}
