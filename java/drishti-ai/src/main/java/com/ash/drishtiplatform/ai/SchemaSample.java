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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** The smallest value that follows a JSON Schema (the subset constrained decoders take): enum and const first, then by type, required keys of objects. */
final class SchemaSample {
    private SchemaSample() {}

    static JsonNode of(String schemaJson) {
        return of(JsonHttp.parse(schemaJson));
    }

    static JsonNode of(JsonNode s) {
        JsonNodeFactory f = JsonNodeFactory.instance;
        if (s.has("const")) {
            return s.get("const");
        }
        if (s.path("enum").isArray() && !s.get("enum").isEmpty()) {
            return s.get("enum").get(0);
        }
        for (String k : new String[] {"anyOf", "oneOf"}) {
            if (s.path(k).isArray() && !s.get(k).isEmpty()) {
                return of(s.get(k).get(0));
            }
        }
        String type = s.path("type").isArray() ? s.path("type").path(0).asText("") : s.path("type").asText("");
        switch (type) {
            case "object": {
                ObjectNode o = f.objectNode();
                JsonNode props = s.path("properties");
                for (JsonNode r : s.path("required")) {
                    o.set(r.asText(), props.has(r.asText()) ? of(props.get(r.asText())) : f.nullNode());
                }
                return o;
            }
            case "array": {
                ArrayNode a = f.arrayNode();
                for (int i = 0; i < s.path("minItems").asInt(0); i++) {
                    a.add(of(s.path("items")));
                }
                return a;
            }
            case "integer":
                return f.numberNode(s.path("minimum").asLong(0));
            case "number":
                return f.numberNode(s.path("minimum").asDouble(0));
            case "boolean":
                return f.booleanNode(false);
            case "null":
                return f.nullNode();
            default:
                return f.textNode("");
        }
    }
}
