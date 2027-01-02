<!-- Copyright (c) 2026 Ashutosh Sinha. Proprietary. All rights reserved. -->
# Changelog

## 0.10.4 (2027-01-02)

- **Built on the Drishti API 1.4.0**, the plugin API and kit of the framework it installs with (framework 2.9.11.i16). The pin moves; the
  library is that of 0.10.3.

## 0.10.3 (2027-01-01)

- **Built on the Drishti API 1.3.0**, the plugin API and kit of the framework it installs with. A Module SDK of that framework holds every
  artifact Drishti AI names.
- The local Sutra model's documents name the second Drishti feature that calls it: the local-model application (L1, one page at a time over a
  server-made plan, off until its ship rule passes).

## 0.10.2 (2026-12-30)

- Documentation checked against the code: the README, the provider examples and the roadmap.

## 0.10.1 (2026-12-29)

- **Built on the Drishti engine API 1.1.0**, the level of the framework that loads Python engines without a JAR. Install it with a framework of this level.

## 0.10.0 (2026-12-20)

- **A `json_schema` response format asks for the json-schema capability only.** `Convert.toLegacy` set JSON mode for every non-text format, so a model listed with `[chat, json-schema]` (the local Sutra profile) was refused "has no json-mode" on a schema request; the schema now wins over JSON mode as `ChatRequest` says. `json_object` (and a schema type with no schema) is JSON mode as before. Test: `ConvertResponseFormatTest`.
- **Answers held to a schema (Sutra S3 b).** `ChatRequest.responseSchema` (a JSON Schema as text) and `seed`; the capability `JSON_SCHEMA`
  (`json-schema` in a provider file). Ollama sends the schema in `format`, the OpenAI-compatible family as `response_format` `json_schema`
  (strict); the mock answers a sample that follows the schema. A provider grants no capability on its own: a model's own list decides. The catalogue
  flags `qwen3`, `qwen3:8b` and `qwen3:4b` on Ollama with `json-schema` (`LlmCatalog` reads the flag).

- **The local Sutra model's profile (Sutra S3 g).** `config/ai/sutra-local.yaml.example` (off as shipped; `sutra-gpu` and `sutra-cpu` at
  temperature 0 with `json-schema`, `catalogue: false`, `think: false`, a fixed context, a short keep-alive),
  `config/ai/sutra-local.Modelfile.example` for an air-gapped site, and `config/ai/sutra-local.weights.lock` (the reference weights: id,
  model-layer sha256, size, licence). `SutraLocalProfileTest`: the profile loads, is off, holds answers to a schema at temperature 0, every model is
  in the lock, and only `.example` files are shipped in `config/ai`. Design: docs/DESIGN.md §3.
- **Build and libraries (i12).** maven-compiler-plugin 3.16.0; AWS SDK 2.61.4 (Bedrock clients); Spring AI 1.1.8 (the last 1.x, runs on Boot 3.5; 2.x is Boot 4).
- **JUnit 6.1.3 (i12).** Jupiter and Platform share one number (6.1.3) in every build; test sources changed only where the compiler or a test said so.
- **Java 25 (i12).** The build level and the compiler plugin (3.14.1) move to Java 25; Java 21 is retired.

## 0.9.1 (2026-12-15)

- The Drishti API pin (`drishti.api.version`) moves from 0.9.0 to 0.11.0.

- `config/mcp/sajha-streams.yaml.example` (from the framework, where A6 first put it): the `streams:` mapping of a SAJHA server file that feeds live tables (the framework's `McpKindsGuardTest` scans it from the sibling checkout, `DRISHTI_AI_HOME`).

## 0.9.0 (2026-12-11): the first release (pre-1.0)

Drishti AI leaves the framework: its Java code (providers and models, the guards around every call, the MCP client, the tool packs) is imported with its history from `kernel/drishti-ai`, with `config/ai` and `config/mcp`.

- `java/drishti-ai-api` (types only: the canonical chat, embedding and tool types, `LlmGateway`, `LlmRegistry`, `McpGateway`, `McpRegistry`, `LlmFactory` as interfaces, `AiRuntime` with its ServiceLoader factory and the AI-off runtime) is what the framework's server compiles against.
- `java/drishti-ai` is the optional implementation: the providers (Anthropic, Azure OpenAI, Bedrock, Cohere, Gemini, Ollama, OpenAI and the OpenAI-compatible family, a mock), the prompt masker and the policy, the MCP clients (Streamable HTTP, a mock). Group `com.ash.drishtiplatform.ai`, package `com.ash.drishtiplatform.ai`.
- Service files are named after their real interfaces (`ai.api.ProviderFactory`, `ai.api.McpClientFactory`), so providers and MCP clients load.
- Retry settings are read through `RetryPolicy.of("drishti.retry", ...)` of Drishti Tools 1.2.0 (the host names the prefix; the keys are the same).
- Builds on Drishti API 0.9.0 (`drishti-plugin-api`, `drishti-plugin-kit`) and Drishti Tools 1.2.0. AI is optional by rule: a framework built with `-Ddrishti.ai.skip=true`, or a server whose jar lacks the implementation, answers `DRS-4019` ("AI is not configured") and nothing else changes.

**Part of Drishti i10a, the structure release (2026-12-11).** The extension API, Drishti AI, the platform engines and Rūpaka are products of their own, the server is carved into capability jars, and every Maven coordinate is `com.ash.drishtiplatform.<product>`. The versions that go together (the index repository's `COMPATIBILITY.md`, row `i10a`):

| Product | Version | Tag |
|---|---|---|
| Drishti (framework) | i10a | `v2.9.11.i_10a` |
| Drishti API | 0.9.0 | `v0.9.0` |
| Drishti AI | 0.9.0 | `v0.9.0` |
| Drishti Platform Engines | 0.2.0 | `v0.2.0` |
| Rachana | 1.7.0 | `v1.7.0` |
| Drishti Elements | 3.8.1 | `v3.8.1` |
| Drishti Lake | 0.9.5 | `v0.9.5` |
| Drishti Tools | 1.2.0 | `v1.2.0` |
| GenUI sample | 1.2.2 | `v1.2.2` |
| Drishti Rūpaka | 0.9.0 | `v0.9.0` |
| Drishti Banking | 1.1.0 | `v1.1.0` |
| Drishti Risk | 0.2.5 | `v0.2.5` |
| Drishti Genomics | 0.1.2 | `v0.1.2` |

Known items of i10a (all products): some Python tools tests that start a JVM are load-sensitive (they pass alone); the Rūpaka standalone host is not in i10a (Rūpaka 0.9.0 is the `rupaka` module);
twelve framework mechanisms are covered only through Banking's tests; the Analytics engine is off by default until measured; the cluster Net tests are parked for Drill B (the final i10).

Upgrade: take the i10a tags with `python clone_all.py --release i10a` and `build_all.py` of the index repository (Drishti AI is built after Drishti API and before the framework); the steps are in the framework's [Deployment and QA guide](https://github.com/drishti-platform/drishti/blob/v2.9.11.i_10a/docs/DEPLOYMENT_AND_QA_GUIDE.md) and, on Windows, [WINDOWS_DEPLOYMENT_i10a.md](https://github.com/drishti-platform/drishti/blob/v2.9.11.i_10a/docs/WINDOWS_DEPLOYMENT_i10a.md).
