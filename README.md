<!-- Copyright (c) 2026 Ashutosh Sinha. Proprietary. All rights reserved. -->

# Drishti AI

> Part of **Drishti 2027.1**, limited availability (internal and partner sites): [release page](https://github.com/drishti-platform/drishti-platform/releases) · [known limitations](https://github.com/drishti-platform/drishti/blob/main/docs/KNOWN_LIMITATIONS.md).

Drishti AI is the platform product that holds all AI and MCP code of the Drishti family: model providers and models, the guards around
every call (masking, budgets, role and rate limits, audit), the MCP client and the Drishti tool packs, and the evaluation harness. It has
its own repository and its own releases, and it sits beside Rachana, Elements and Lake. Rachana and Elements stay
the bedrock; Drishti AI is built on them, not the other way round.

What is here is the Java face: the providers, the guards and the MCP client with its registry and gateway. The Rachana tool pack stays with the
GenUI kit (Rachana's `tools/sajha`) and the Sutra test set with Rachana (`eval/`); [docs/DESIGN.md](docs/DESIGN.md) says how the parts fit.

Its users are the Drishti framework (kernel and modules), Drishti Rupaka (generated BI) and the GenUI kit and sample.

**AI is optional by rule.** Every product starts with no AI configured. Absence turns the AI features off and nothing else.

**A local model, held to a schema.** A request may carry an answer schema; a model that lists `json-schema` (Ollama, the OpenAI-compatible
family) is held to it. The local Sutra model is one such provider file for a model server of the bank's own (off as shipped; Drishti never fetches
or ships weights): docs/DESIGN.md §3.

## What is here

| Part | What it holds |
|---|---|
| `java/drishti-ai-api` | the types and interfaces a host compiles against: the canonical chat, embedding and tool types, the LLM and MCP gateways and registries, and the runtime that finds the implementation (or the AI-off runtime) |
| `java/drishti-ai` | the optional implementation: model providers (Anthropic, Azure OpenAI, Bedrock, Cohere, Gemini, Ollama, OpenAI and the OpenAI-compatible family, a mock), the prompt masker and the policy, and the MCP clients (Streamable HTTP, a mock) |
| MCP gateway for live feeds | the framework's MCP live feeds (a live table that follows an MCP tool) call through this repository's `McpGateway` and `McpRegistry`, so the allow-lists, the budgets and the audit apply to a feed as to any call |
| `config/ai`, `config/mcp` | one example file per provider and per MCP server (`*.yaml.example`); the local Sutra model's profile (`sutra-local.yaml.example`), its Modelfile example and its weights lock |

The Maven group and the Java package are `com.ash.drishtiplatform.ai`. The framework carries no copy: its server compiles against
`drishti-ai-api`, and its executable jar carries the implementation unless it is built with `-Ddrishti.ai.skip=true`. Without the
implementation, AI answers `DRS-4019` ("AI is not configured") and nothing else changes.

## Build

```text
cd java && ./mvnw clean verify      # JDK 25
```

Drishti Tools and Drishti API are installed first (from their release tags, or into a scratch repository with `-Dmaven.repo.local`).

Use it from a host: build `AiRuntime.Settings` (the switch, the two absolute folders, the policy, the audit sinks) and call `AiRuntime.open(settings)`;
it returns the registries and gateways, or an AI-off runtime when the implementation is not on the class path.

## IDE

Open `java/pom.xml` as the project in IntelliJ IDEA (JDK 25 as the project SDK, Maven runner JRE: Use Project JDK) or as a Maven project in VS Code
(Extension Pack for Java). The reactor is two modules (`drishti-ai-api`, `drishti-ai`); the tests run from the IDE as ordinary JUnit tests, with
no outside service. There is no Python package yet, so no PyCharm project.

## Compatibility

This is **Drishti AI 0.10.4** (Drishti s16), built on the Drishti API 1.4.0 and Drishti Tools 1.3.1; framework 2.9.11.i16 installs it, and its Module SDK holds every artefact Drishti AI names.

| Needs | Where the pin is |
|---|---|
| Drishti Tools | `java/pom.xml` |
| Drishti API (`drishti-plugin-api`, `drishti-plugin-kit`) | `drishti.api.version` in `java/pom.xml`; override it on the command line (`-Ddrishti.api.version=<version>`) to build against another release of the API |

The versions that go together are in the index repository's [COMPATIBILITY.md](https://github.com/drishti-platform/drishti-platform/blob/main/COMPATIBILITY.md). Release notes: [CHANGELOG.md](CHANGELOG.md).

## Documents

| Document | What it is |
|---|---|
| [docs/DESIGN.md](docs/DESIGN.md) | The design: rules, the two modules, providers, the guards, MCP, configuration, consumers, testing |
| [docs/ROADMAP.md](docs/ROADMAP.md) | What is designed and not built |
| [CHANGELOG.md](CHANGELOG.md) | Release notes |

## Licence

See [LICENSE](LICENSE).
