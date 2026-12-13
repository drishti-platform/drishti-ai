<!-- Copyright (c) 2026 Ashutosh Sinha. Proprietary. All rights reserved. -->

# Drishti AI: design

**Status:** the design the repository was built from; `java/drishti-ai-api` and `java/drishti-ai` hold the built parts, and the README lists what is here. **Grounded in:** the framework checkout at tag `v2.9.11.i_9f` (kernel module
`kernel/drishti-ai`, `config/ai`, `config/mcp`, the server's AI classes), the GenUI sample (`drishti-genui-sample/app`), the Rachana
repository (`eval/`, the GenUI kit) and the Drishti Rupaka design (section 13, "Drishti AI as its own product"). Anything marked **new**
does not exist today.

## Contents

1. [Purpose and scope](#1-purpose-and-scope)
2. [Principles](#2-principles)
3. [What moves today, and what stays](#3-what-moves-today-and-what-stays)
4. [Target layout](#4-target-layout)
5. [Public API and the stability promise](#5-public-api-and-the-stability-promise)
6. [Providers and the model registry](#6-providers-and-the-model-registry)
7. [Guards](#7-guards)
8. [MCP client and the Drishti tool packs](#8-mcp-client-and-the-drishti-tool-packs)
9. [Configuration](#9-configuration)
10. [Who consumes it, and how](#10-who-consumes-it-and-how)
11. [Versioning and compatibility](#11-versioning-and-compatibility)
12. [Testing](#12-testing)
13. [Migration: the i10 wave](#13-migration-the-i10-wave)
14. [Risks](#14-risks)
15. [Open questions and assumptions for the owner](#15-open-questions-and-assumptions-for-the-owner)

---

## 1. Purpose and scope

### 1.1 Purpose

Three different products need a language model: the Drishti framework (the Ask command bar, the BI copilot, the GenUI ask), Drishti
Rupaka (describe a dashboard in words) and the GenUI kit with its sample application (an agent that writes a screen description from a
question). Each reached for AI in its own way. The framework has the largest and best-governed layer, in `kernel/drishti-ai`. The GenUI
sample carries a second, smaller one in Python (`app/llm.py`, `app/mcpclient.py`, `app/agent.py`, `app/redact.py`), written after the same
sajhamcpserver design. That is two ways to do one job.

Drishti AI makes it one. It is a platform product with its own repository and its own versions, listed in the index (`platform.yaml`) and
pinned by the products that use it. It takes all AI and MCP code out of the kernel, so the kernel is a kernel again and the people who
use only Rachana, Lake or the framework without AI carry none of it.

### 1.2 In scope

| Area | What Drishti AI holds |
|---|---|
| Providers and models | The provider and model abstractions (after sajhamcpserver's `LLMProvider` and `LLMModel`), the registry and catalogue, every provider implementation, token sources for cloud authentication |
| Guards | Prompt masking, the policy hooks around every call (roles, rate, daily cost cap), the call tally, capability checks, the audit record shape, the names-only offer rules and typed response contracts that the products share |
| MCP | The MCP client (Streamable HTTP and a mock), the registry and gateway with their allow-lists, the tool base class, the Drishti tool packs that expose Drishti capabilities to outside agents and the Rachana tool pack the GenUI kit uses |
| Evaluation | The record-and-replay harness, tasks, fixtures and tiers used to judge prompt-to-result quality, with no network by default |
| Faces | A Java face (host services for the kernel, modules, Rupaka) and a Python face (for the GenUI kit and sample and for embedding in Python hosts) |
| Configuration schema | The shape of the provider and MCP files, the policy keys, and the generated documentation of them |

### 1.3 Out of scope

| Not here | Where it lives instead |
|---|---|
| HTTP controllers, routes and screens (`AiController`, the Ask bar, the BI copilot UI) | The host. The kernel keeps thin controllers that call the library, and Rupaka keeps its own |
| Feature prompts that are specific to a host (the Ask prompt, the BI copilot prompts, the GenUI ask card) | The product that owns the feature. Drishti AI offers the building blocks and the rules; it does not know what a dashboard or a pivot is |
| Any model weights, training or fine-tuning | Nowhere. Drishti calls models over the network or on the machine; it does not train them |
| Valuation, risk numbers, any computation of a result | The engines. Drishti never prices, and a model never produces a number the user relies on: numbers come from the engines |
| The sajhamcpserver itself | Its own project. Drishti AI is a client of it, as of any MCP server, and mirrors its abstractions |
| Rachana grammar, the compiler, Elements | Rachana and Elements. Drishti AI depends on them where it needs them (section 8.4), never the reverse |

---

## 2. Principles

These are the owner's standing rules, applied to this product.

| Rule | Consequence here |
|---|---|
| **Optional by rule** | No AI configured means no AI routes, buttons or calls. Absence turns AI features off and nothing else. Every product starts with no model file and no MCP file. No outbound network call is made while AI is off |
| **One way per job** | One provider abstraction, one gateway, one MCP client, one evaluation harness, across Java and Python. The GenUI sample's own copy is retired in favour of the Python face |
| **Mirror sajhamcpserver** | Class names, method names and canonical types follow sajhamcpserver's design (`LLMProvider`, `LLMModel`, canonical chat types, factory, registry, settings, governed model, `BaseMCPTool`); Java uses the camelCase of the same names. This stays a read-only mirror: Drishti AI never modifies sajhamcpserver |
| **Lean and streamlined** | The move adds nothing in its first release but packaging, a version and contract tests. Duplicates are removed, not carried |
| **Server computes** | Models propose; the server and its engines compute. A model never returns a figure that is shown as a result |
| **Explicit paths** | Every file location is absolute or anchored to a named root. A resolved path is visible. No bare relative path |
| **Secrets never printed, never rewritten** | Keys come from the environment (`${NAME}`); a literal key in a file is refused and never printed. The server never writes a file that holds a secret |
| **One configuration document** | Every key of this product is listed in the platform's single configuration document, generated from the schema and checked |
| **Minimal heap, zero copy** | No large buffers are held. Streaming answers pass through; embeddings are returned as primitive arrays or Arrow when a host asks |
| **No bespoke UI** | Drishti AI draws nothing. Admin screens for it are built by the host from Elements |

---

## 3. What moves today, and what stays

### 3.1 Inventory of the kernel module

`kernel/drishti-ai` is 6,662 lines of main code in 68 Java files (about 9.4K with its tests). The Maven artifact is `com.ash.drishti:drishti-ai`;
the Java package is `com.ash.drishti.ai` with a sub-package `com.ash.drishti.ai.llm` that already holds the sajha-style twin of the abstractions.
Line counts below are from the `v2.9.11.i_9f` checkout, rounded to what matters.

| Path (under `kernel/drishti-ai/src/main/java/com/ash/drishti/ai/`) | Lines | Role | Moves to |
|---|---|---|---|
| `LlmProvider`, `BaseProvider`, `ProviderFactory`, `ProviderFactories`, `ProviderConfig`, `ProviderConfigLoader` | ~490 | Provider interface, base, factory and the loader of one YAML per provider | core |
| `LlmRegistry` | 274 | Holds the live providers, reload on file change, health | core |
| `LlmCatalog`, `ModelInfo`, `Capability` | ~240 | The model catalogue, one model's facts, capability flags (chat, tool-calls, streaming, embeddings) | core |
| `LlmGateway` | 93 | The one entry for a call: policy before, provider, policy after, tally | core |
| `LlmPolicy`, `DefaultLlmPolicy`, `PolicySettings`, `CallContext` | ~230 | The hooks around every call and their default behaviour | core (guards) |
| `PromptMasker` | 108 | Masks redacted fields and extra patterns in every prompt | core (guards) |
| `CallTally`, `Usage`, `LlmException`, `ChatRequest`, `ChatResponse`, `ChatMessage`, `ToolSpec`, `ToolCall`, `EmbeddingModel` | ~330 | Health counters, token usage, error, the chat types | core |
| `llm/*` (`LLMProvider`, `LLMModel`, `ChatModel`, `EmbeddingModel`, `Canonical`, `ChatCompletion`, `ChatCompletionChunk`, `ChatCompletionRequest`, `Embeddings*`, `LLMFactory`, `LLMProviders`, `LLMProviderFactory`, `GovernedModel`, `ProviderBase`, `ModelInfo`, `ModelCapabilities`, `HealthStatus`, `Convert`, `ListPublisher`) | 1,512 | The sajha-style abstractions and canonical types, and a governed model that applies policy | core |
| `JsonHttp`, `HttpProvider`, `OpenAiCompatProvider` | ~560 | The shared HTTP layer (TLS, proxy, retries) and the OpenAI-compatible provider that serves a dozen vendors by configuration | providers |
| `AnthropicProvider`, `AzureOpenAiProvider`, `EntraTokenSource`, `GeminiProvider`, `CohereProvider`, `OllamaProvider`, `MockProvider` | ~1,060 | One provider each; the token source is for Azure's identity sign-in | providers |
| `BedrockProvider` | 459 | AWS Bedrock through the AWS runtime and control-plane modules | providers (own artifact: heavy dependency) |
| `SpringAiOpenAiProvider` | 194 | The Spring AI adapter | providers (see 4.3 and question 15.4) |
| `McpClient`, `McpClientFactory`, `StreamableHttpMcpClient`, `MockMcpClient`, `McpTypes`, `McpServerConfig`, `McpServerConfigLoader` | ~720 | The MCP client for Streamable HTTP (session based, JSON and event-stream answers), a mock, the server file loader | mcp |
| `McpRegistry`, `McpGateway` | 357 | Live servers, allow-lists per server and tool, the call path with tally | mcp |
| `llm/BaseMcpTool` | 154 | The tool base class (Java twin of sajha's `BaseMCPTool`): schema checking, metrics | mcp (tool packs) |

Tests under `kernel/drishti-ai/src/test` (about 2,750 lines) move with their classes: `LLMContractTest`, `LlmLayerTest`,
`HttpProvidersTest`, `HttpProvidersContractTest`, `ProviderTlsTest`, `RetryRecoveryTest`, `AskModelContractTest`, `McpLayerTest`,
`BaseMcpToolTest`, `ProviderSettingsFileTest`, `AiProxyTest`, and the test servers `FakeLlmServer` and `StubServer`. `SajhaMcpLiveTest` moves
as an opt-in live test (section 12.4).

### 3.2 Configuration, schemas and documents that move

| Item | Location today | Role |
|---|---|---|
| `config/ai/*.yaml.example` (22 files) | `config/ai/` | One example per provider type: `anthropic`, `azure_openai`, `bedrock`, `cohere`, `deepseek`, `fireworks`, `gemini`, `groq`, `huggingface`, `lmstudio`, `mistral`, `mock`, `ollama`, `openai`, `openai_compatible`, `openrouter`, `perplexity`, `together`, `vllm`, `xai`, plus `ask_model` and `server` |
| `config/mcp/*.yaml.example` (2 files) | `config/mcp/` | `sajha` and `mock` MCP server examples |
| AI and MCP chapters of the admin guide, the settings catalogue rows for `drishti.ai.*` and `drishti.mcp.*` | `docs/`, generated | Re-generated from Drishti AI's schema (section 9.4) |
| The Python AI layer of the GenUI sample | `drishti-genui-sample/app/llm.py` (225), `mcpclient.py` (181), `agent.py` (234), `redact.py` (70) | A second provider abstraction (anthropic, openai, openai_compatible, mock), an MCP client and a tool-using agent loop. Retired in favour of the Python face |
| The Rachana tool pack, today the five tools of the mock MCP server | `drishti-genui-sample/app/mcp.py` (208) over the GenUI kit in `drishti-rachana` (`rachana_genui`: catalogue, checker, boards, rows) | `search_fragments`, `get_fragment`, `describe_data`, `check_sutra`, `publish_ui` |
| The evaluation harness | `drishti-rachana/eval/rachana_eval.py` (553) with `tasks/`, `fixtures/`, `replays/`, `heldout/`, `tests/` | Record and replay, tiers of tasks |

### 3.3 What stays in the kernel: the seam

The kernel keeps no model call and no MCP call. It keeps the **host side of the seam**: wiring, controllers, and the prompts that belong to its
own features. Today these classes import the AI package (found by searching for `com.ash.drishti.ai` outside the module):

| Class (under `kernel/drishti-server/src/main/java/com/ash/drishti/server/`) | Lines | Role | After the move |
|---|---|---|---|
| `ai/AiConfiguration` | 172 | Builds the registry, gateway, policy and MCP beans from `drishti.ai.*` and `drishti.mcp.*` | stays; shrinks to one `AiHost` builder call |
| `ai/AiProperties`, `ai/McpProperties`, `ai/AiErrors` | 145 | The Spring properties records (`drishti.ai.*`, `drishti.mcp.*`) and error mapping | stay as the binding of kernel properties to Drishti AI's settings (section 9.2) |
| `api/AiController` | 231 | `GET /api/v1/admin/ai`, `/admin/mcp/{server}/tools`, `POST /admin/ai/test`, `GET /ai/models`, `POST /ai/chat`, `POST /ai/mcp/{server}/tools/{tool}` | stays; a thin controller over the library |
| `explain/AskService`, `AskPrompt`, `AskConfiguration`, `AskProperties`, `AskRateLimiter` | ~550 | The Ask command bar: its prompt, its limits | stay (a host feature) |
| `bi/ai/BiAiService`, `BiAiCopilot`, `BiAiPrompts`, `BiAiController`, `BiAiProperties` | ~1,160 | The BI copilot | stay now; they follow BI to Drishti Analytics, or are replaced by Rupaka, in i10 |
| `genui/GenUiAsk`, `GenUiAskCard`, `GenUiAskController`, `GenUiConfiguration` | ~950 | The GenUI ask feature | stay as host code; they use only the Java face |
| `lifecycle/RetryService`, `lifecycle/PackReloadConfiguration`, `bi/BiQueryConfiguration` | ~430 | Small uses of the registry or its types (reload, retry, a bean) | stay; edited to the new package or port |
| `testing/drishti-it/.../ArchitectureRulesTest` (rule `aiLayerDependsOneWay`) | n/a | Today: the AI package must not depend on engine, server, identity, Rachana or packs | replaced by the guard in section 13.5 |
| `testing/drishti-modules-it/.../ai/AiApiTest`, `bi/ai/BiAiTest` | n/a | Tests of the endpoints and the copilot | stay; run against the dependency |

The seam in the kernel is therefore **one interface and one builder**: the kernel depends on `drishti-ai-api` (types and the `AiHost`
service interface) and on a runtime artifact it loads only when AI is enabled. No kernel class instantiates a provider or an MCP client. The
kernel's configuration properties (`drishti.ai.enabled`, `dir`, `watch`, `poll-ms`, `default-model`, `policy.*`; `drishti.mcp.enabled`,
`dir`, `watch`, `poll-ms`, `audit`, `server-roles`, `tool-roles`, `server-features`) keep their names and meaning, so no operator edits a
file because of the move.

---

## 4. Target layout

### 4.1 Repository

```
drishti-ai/
  java/                      Maven multi-module; its own wrapper (mvnw), like the other products
    drishti-ai-api/          interfaces, canonical types, settings records, exceptions: no I/O, no HTTP
    drishti-ai-core/         registry, gateway, policy, masking, tally, file loaders, the governed model
    drishti-ai-providers/    OpenAI-compatible, Anthropic, Azure OpenAI, Gemini, Cohere, Ollama, mock, shared HTTP layer
    drishti-ai-bedrock/      Bedrock provider (AWS modules isolated)
    drishti-ai-mcp/          MCP client, registry, gateway, BaseMcpTool, mock client
    drishti-ai-toolpacks/    Drishti tool packs, incl. the Rachana tool pack (Java binding)
    drishti-ai-eval/         the Java side of the harness (replay client, fixtures reader)
    drishti-ai-testkit/      FakeLlmServer, StubServer, recorded fixtures reader: test scope for every user
  python/
    pyproject.toml           package drishti_ai
    src/drishti_ai/          llm/, mcp/, guards/, toolpacks/, eval/, config/
    tests/
  eval/                      tasks, fixtures, replays (see 12.3)
  config/                    ai/*.yaml.example, mcp/*.yaml.example, schema/*.json (generated documentation source)
  docs/                      DESIGN.md (this), generated reference
  run-configs/               IntelliJ, PyCharm and VS Code launchers (the family IDE rule)
  tools/                     the family's tooling: guard scripts, doc generator, fixture recorder
  LICENSE
```

The layout follows the sibling products: `java/` with its own wrapper, a `python/` package, no files in the repository root beyond the
standard set.

### 4.2 Maven coordinates

Group `com.ash.drishti`; artifacts `drishti-ai-api`, `drishti-ai-core`, `drishti-ai-providers`, `drishti-ai-bedrock`, `drishti-ai-mcp`,
`drishti-ai-toolpacks`, `drishti-ai-eval`, `drishti-ai-testkit`, with one BOM `drishti-ai-bom` so a consumer pins one version. **New**: all
artifact ids except `drishti-ai`, which today is the single kernel jar.

### 4.3 Dependency rules inside the product

| Module | May depend on | Must not depend on |
|---|---|---|
| `api` | JDK only | everything else |
| `core` | `api`, a JSON library, YAML | HTTP clients, any provider SDK, Spring |
| `providers` | `api`, `core`, the JDK HTTP client | the AWS SDK; Spring (except in the optional Spring AI adapter, see below) |
| `bedrock` | `providers`, the AWS runtime and control-plane modules, the JDK and `url-connection`/`apache5` HTTP clients (today's choice, no Netty) | the rest of AWS |
| `mcp` | `api`, `core`, the JDK HTTP client | providers |
| `toolpacks` | `api`, `mcp`, Rachana (the GenUI kit's Java parts) where a tool needs it | Drishti kernel, server, engine |
| `eval` | `api`, `core`, `testkit` | providers (it replays recorded answers) |

Two points differ from the kernel module today. First, **Spring leaves the core**. `kernel/drishti-ai` depends on
`spring-ai-starter-model-openai` through `SpringAiOpenAiProvider` (194 lines) and on the host's Spring through nothing else in the package.
The recommendation is to move that adapter to an optional artifact, or to drop it if the plain OpenAI-compatible provider (199 lines, JDK
HTTP) already covers its use; this is question 15.4. Second, **the AWS SDK is isolated** in `drishti-ai-bedrock`, so a host that does not
use Bedrock does not carry it.

The one-way dependency rule that the kernel enforces today with ArchUnit (`aiLayerDependsOneWay`: the AI layer does not depend on the
engine, server, identity, Rachana or packs) moves into this repository as the same test, strengthened: the product depends on **nothing
of Drishti** except, in `toolpacks` only, on Rachana.

### 4.4 Python package

`drishti_ai` mirrors the Java split: `drishti_ai.llm` (provider, model, canonical types, factory, the registry), `drishti_ai.guards`
(masking, policy, tally), `drishti_ai.mcp` (client, registry, gateway, `BaseMCPTool`), `drishti_ai.toolpacks`, `drishti_ai.eval`,
`drishti_ai.config`. It uses the standard library's HTTP client (as the sample's `llm.py` does today), so it needs no third-party
package for the basic path. Names follow sajha's snake_case; the Java names are the camelCase of the same. The package is built and
installed by the **owner's own interpreter**: Drishti AI creates no virtual environment and installs nothing automatically; a setup check
only prints the command to run.

---

## 5. Public API and the stability promise

### 5.1 Java API

The surface is the types the kernel already uses, tidied into `drishti-ai-api`. Names are the existing ones.

| Type | Role |
|---|---|
| `LLMProvider` | `fromSettings`, `active`, `models`, `model`, `chatModel`, `embeddingModel`, `health`, `describeConfig`, `close` (as in sajha) |
| `LLMModel`, `ChatModel`, `EmbeddingModel` | One model: `info`, `chatCompletionsCreate`, `chatCompletionsStream`, `embeddingsCreate` and the asynchronous forms, taking a request object or fields |
| `Canonical` and the chat types | `ChatCompletionRequest`, `ChatCompletion`, `ChatCompletionChunk`, `EmbeddingsRequest`, `EmbeddingsResponse`, `ModelInfo`, `ModelCapabilities`, `HealthStatus`, `ChatMessage`, `ToolSpec`, `ToolCall`, `Usage` |
| `LlmGateway` | The entry point a host calls. A call carries a `CallContext` (user, roles, feature) and goes through the policy |
| `LlmPolicy`, `PolicySettings`, `DefaultLlmPolicy` | The guard hooks (section 7) |
| `LlmRegistry` | `get`, list, reload, health |
| `McpClient`, `McpGateway`, `McpRegistry`, `McpTypes` | The MCP side (section 8) |
| `BaseMcpTool` | The tool base class: three abstract methods (`execute`, `getInputSchema`, `getOutputSchema`), tracking in `executeWithTracking` |
| `AiHost` (**new**) | The seam a host sees: `AiHost.build(AiSettings, HostServices)` returns the gateway, registries and a close handle. The kernel and Rupaka call it once |
| `HostServices` (**new**) | What a host lends: the redaction field list, the audit sink, the clock, the secret reader, the principal lookup. Everything the library needs from the host is here, so the library knows no Drishti class |

Today the two parallel type sets (`com.ash.drishti.ai.*` and `com.ash.drishti.ai.llm.*`, each with its own `ModelInfo` and `EmbeddingModel`)
are a duplicate. The extraction does **not** merge them, to keep it mechanical; the first minor release after the move retires the older
set in favour of the `llm` set, with a compatibility shim for one release. See question 15.3.

### 5.2 Python API

| Module | Public names |
|---|---|
| `drishti_ai.llm` | `LLMProvider`, `LLMModel`, `canonical` types, `factory`, `registry` |
| `drishti_ai.guards` | `Policy`, `DefaultPolicy`, `mask`, `CallTally` |
| `drishti_ai.mcp` | `McpClient` (streamable HTTP, JSON and event-stream answers, session id kept), `McpRegistry`, `BaseMCPTool` |
| `drishti_ai.toolpacks` | `rachana` (the five tools), `drishti` (section 8.3) |
| `drishti_ai.eval` | `run`, `record`, `replay` |
| `drishti_ai.config` | `load_settings(path_or_dict)` |

A small **agent loop** (the tool-using loop in `agent.py` today: the model gets the question and the tools, calls them, checks its output
with `check_sutra`, repairs it from the problems named, publishes) is a Python helper in the face, as a documented example of using the
pieces. It is not a framework: hosts own their agent loops.

### 5.3 Stability promise relative to API 1.0

The Drishti kernel API reaches 1.0 in i10. The relationship:

| Layer | Promise |
|---|---|
| The kernel's own API (1.0) | **Does not expose Drishti AI types.** The kernel API holds no `LLM*` or `Mcp*` type. A module that wants AI declares the dependency on the Drishti AI product (the same way an application declares `requires:` on a product pin), and uses its API directly |
| `drishti-ai-api` and `drishti_ai` public names | Semantic versioning from 1.0 of Drishti AI. A major version may remove; a minor adds only; a patch fixes. Before 1.0, minor versions may break, and the changelog says exactly how |
| Configuration keys and file shapes | A key is renamed or removed only in a major version and is read for one major version under both names with a warning |
| The wire behaviour toward providers | Not an API. A provider's own changes are absorbed in a patch release; a change to what is sent (a new header, a new field) is noted in the changelog |
| The mirror of sajha | Not a promise of equality. Drishti AI mirrors names and method signatures at a recorded sajha version (section 11.4); if sajha's design moves, Drishti AI adopts the change deliberately in a minor or major version |

Because Rupaka and Drishti pin versions, the practical promise is simpler: **a pinned version does not change**, and a version bump is a
deliberate row in the index.

---

## 6. Providers and the model registry

### 6.1 Provider types today

The loader reads one YAML per provider from the configured folder. The `type` key picks the implementation:

| Type value | Implementation | Notes |
|---|---|---|
| `openai`, `openai_compatible` | `OpenAiCompatProvider` | Chat completions at `<base-url>/chat/completions`; also covers `lmstudio`, `vllm`, `openrouter`, `groq`, `together`, `fireworks`, `deepseek`, `mistral`, `perplexity`, `xai`, `huggingface` by their base addresses |
| `anthropic` | `AnthropicProvider` | The Messages API; `anthropic-version` header configurable; tools supported |
| `azure_openai` | `AzureOpenAiProvider` | With `EntraTokenSource` for identity sign-in as an alternative to a key |
| `bedrock` | `BedrockProvider` | AWS identity from the host's AWS credentials chain, never from a file Drishti writes |
| `gemini`, `cohere` | `GeminiProvider`, `CohereProvider` | |
| `ollama` | `OllamaProvider` | A local model |
| `mock` | `MockProvider` | Scripted; no network. The default in tests and in the sample |
| `server` | **console only** in `config/ai/server.yaml.example` | Delegates every call to the Drishti server's AI API so keys, policy and audit live in one place. Not a server type |

Each provider file declares `base-url`, `api-key` (as `${ENV}`), `timeout`, `retries` (extra tries for HTTP 429, 5xx and network
failures), `live-models` (use only the listed models, or also ask the service), `default-model`, `models` (each with `name`, `id`,
`max-tokens`, `capabilities`, optional `cost-per-1k-input`, `cost-per-1k-output`), and optionally `tls` (`ca-file`, mutual TLS) and `proxy`
(`url`). These keys exist today (see `config/ai/ask_model.yaml.example`, `anthropic.yaml.example`). Drishti AI keeps them.

### 6.2 The registry and catalogue

`LlmRegistry` holds the live providers, reloads on file events or by polling (`watch: auto | poll | off`, `poll-ms`), and keeps the
`CallTally` of each provider across reloads. `LlmCatalog` lists logical model names, written `provider/model`; a bare model name works when
it is unique, which is what `default-model` and `GET /api/v1/ai/models` use. Drishti AI keeps this behaviour exactly.

Two points are **new**:

* **Model registry as data.** The catalogue exposes a stable, versioned JSON shape of a model (`id`, `provider`, `capabilities`,
  `context-window`, `price-unit`, `status`). `context-window` is a new optional key so a host can size a prompt. The registry never
  invents a value: absent means unknown.
* **Provider plug-in point.** A host or a third party can add a provider by implementing `LLMProvider` and registering a
  `LLMProviderFactory` under a new `type`, by Java `ServiceLoader` and by Python entry point. There is no registration in a file, because a
  file the server reads must not load code.

### 6.3 Embeddings and streaming

Embeddings and streaming are part of the abstraction (`EmbeddingModel`, `chatCompletionsStream`, `ChatCompletionChunk`) and are
capabilities a provider declares. A call for a capability the model does not declare fails at the gateway with a clear error, not at the
provider.

---

## 7. Guards

Every model call goes through `LlmGateway`, and so through `LlmPolicy.before` and `after`. This is the only path; a host cannot reach a
provider around it. There is no second code path.

| Guard | Today | In Drishti AI |
|---|---|---|
| **Redaction (masking)** | `PromptMasker` masks the fields named in `drishti.security.redact`, plus `policy.mask-patterns` (regular expressions), in every prompt (`mask-redacted`, default true) | The same. The list of redacted fields comes through `HostServices`, so Drishti AI does not read the kernel's security settings. The Python face takes the list as a setting (the sample's `redact.py` is absorbed) |
| **Allow-lists** | Roles per feature (`policy.features.[name].roles`); MCP roles per server (`drishti.mcp.server-roles`), per tool (`tool-roles`), features per server (`server-features`), and `allowed-tools` in a server file | The same keys. An empty list means every signed-in user for roles, and every tool the key can see for `allowed-tools`. The documentation advises listing the few tools a feature needs |
| **Rate limits** | `per-user-per-minute`, `per-user-per-day`, a per-feature `per-user-per-minute`; 0 means none | The same |
| **Budgets** | `cost-per-user-per-day` in the unit of each model's prices; a model with 0 prices is free and never capped | The same. **New**: an optional `cost-per-call-max` guard that refuses a request whose maximum possible cost (input tokens plus `max-tokens`, at the model's prices) exceeds it, estimated before the call |
| **One request in flight** | Per-user in the default policy | The same |
| **CallTally** | Per provider and per MCP server: calls, failures, last ok, last failure, last error | The same, exposed through `describeConfig` and `health` so a host can show them. Counters live in memory and persist across reloads, not across restarts |
| **Capability check** | `Capability` flags per model (chat, tool-calls, streaming, embeddings) | The same, enforced at the gateway |
| **Audit** | One record per call when `audit` is true; metadata only | The same record, written to the host's audit sink (`HostServices.audit`). Fields: time, user, feature, model, rounds, input and output tokens, cost, outcome, and a hash of the prompt card when the caller supplies one. **Never** the prompt, the model's words or a row |
| **Injection** | Text in a passage, file or column name is data: quoted, length-cut; response contracts leave the model nothing to return but offered ids (Rupaka design, 13.3) | Shared helpers: a length cutter, a quoting helper and a **typed response contract** checker (a JSON schema with enumerated ids). The contract is supplied by the feature; the check and the refusal are shared |
| **Secrets** | A literal key in a file is refused and never printed; keys come from `${ENV}` | The same. Error messages and logs run through one scrubber that removes every configured secret value |

The shape of a call is the one the Rupaka design states: control flow only. The offer goes in (names, masked, with a hash of the prompt
card) and a typed brief or patch comes out. The policy decides who may call, how often and at what cap.

---

## 8. MCP client and the Drishti tool packs

### 8.1 The client

`StreamableHttpMcpClient` speaks MCP over Streamable HTTP. It handles both specification eras at one `/mcp` endpoint: the session-based one
(the one Drishti speaks: initialise, keep the session id, then call) and the older one; answers may come as JSON or an event stream.
`McpClient` is the interface; `MockMcpClient` is a scripted client with no network. `McpServerConfigLoader` reads one YAML per server from
`config/mcp`; `McpRegistry` holds the live servers with the same reload behaviour as the model registry; `McpGateway` is the call path:
role check (`server-roles`, `tool-roles`, `server-features`), `allowed-tools` filter, call, tally, audit. A server file looks like
`config/mcp/sajha.yaml.example`: `transport: streamable-http`, `url`, `timeout`, `headers` (values as `${ENV}`), `allowed-tools`, and
optional `tls`.

The host endpoints stay in the kernel (section 3.3): `GET /api/v1/admin/mcp/{server}/tools` lists a server's tools, and
`POST /api/v1/ai/mcp/{server}/tools/{tool}` calls one. They are thin: they build a `CallContext` and call `McpGateway`.

### 8.2 Tools: the base class

`BaseMcpTool` is the Java twin of sajha's `BaseMCPTool`: a tool is built from a config map (`name`, `description`, `version`, `enabled`,
...), implements `execute`, `getInputSchema` and `getOutputSchema`, and `executeWithTracking` validates the arguments against the input
schema, runs, and keeps calls, errors, last-called and last-error. The Python class has the same shape (`BaseMCPTool` in
`drishti_ai.mcp`). A tool's output is data; nothing in it is ever treated as an instruction to the model beyond what the host's prompt
allows.

### 8.3 How a host registers tools

A **tool pack** is a named set of tools with one entry point that a host calls with its own services. Two directions exist and are kept
apart.

| Direction | What it is | How a host uses it |
|---|---|---|
| **Outbound** (the host's model calls tools) | The host's own agent or feature gives a model the tools of one or more MCP servers, or of a local pack | `McpRegistry` serves remote servers; a local pack is registered with `ToolPacks.register(pack, hostServices)` and appears as a server named after the pack (an in-process server, no network) |
| **Inbound** (an outside agent calls Drishti) | Drishti's capabilities offered as tools to an external agent such as a desktop assistant | The host mounts the pack on its own MCP endpoint: `ToolPacks.endpoint(pack)` returns a request handler that the host puts behind its own authentication. Drishti AI adds no listener |

A pack declares: its name, its tool list with schemas, the **services it needs** (for example, "a data reader as the user", "a board store")
and a **minimum host contract version**. The host supplies the services through `HostServices`-style ports. A pack never reaches the host's
internals; if a service is missing the pack lists no tools and says why. Every tool call runs as the calling user, through the gateway's
allow-lists and audit.

**The Drishti tool packs** (**new** as named packs; today there are only the sample's five tools):

| Pack | Tools | Needs from the host |
|---|---|---|
| `rachana` | `search_fragments`, `get_fragment`, `describe_data`, `check_sutra`, `publish_ui`; the streaming trio `begin_ui`, `add_panel`, `end_ui` (the kit's `stream.py` already drives these) | a catalogue (the kit), a data description port, a board store, row sources |
| `drishti-data` (inbound, proposed) | read-only: list tables, describe a table, run a bounded query as the calling user | the kernel's table and query services; row-rule RBAC applied to the user |
| `drishti-admin` (inbound, proposed, off by default) | health and status of the host | the host's status services |

Only `rachana` is committed here, because the GenUI kit uses it today. `drishti-data` and `drishti-admin` are proposals that need the
owner's decision (question 15.6); a model must never be able to perform an action the signed-in user could not.

### 8.4 The Rachana tool pack

The GenUI kit (`rachana_genui`: catalogue, checker, boards, rows) already implements the five tools' behaviour. Today the sample serves
them by a mock MCP server (`app/mcp.py`) that imports the kit's code. The tool pack separates three things:

| Part | Owner after the move |
|---|---|
| The tools' behaviour (catalogue search, the checker with the compiler on V8, the board store, row sources) | Rachana: the GenUI kit stays in `drishti-rachana`; Drishti AI does not copy it |
| The tools' MCP surface (names, schemas, the `tools/list` and `tools/call` binding, tracking, allow-lists) | Drishti AI: `drishti_ai.toolpacks.rachana` and the Java binding in `drishti-ai-toolpacks` |
| The data behind `describe_data` and `publish_ui` row sources | The host: an adapter implements the data port. The sample serves a mock bank's tables; Drishti serves the real catalogue; Rupaka serves its models |

So Drishti AI depends on Rachana (and not the reverse), which matches the layering: Rachana and Elements are the bedrock. Rachana releases
first; the index lists `rachana` before `ai`.

---

## 9. Configuration

### 9.1 Where files live

Provider files live in `<drishti-site>/ai` and server files in `<drishti-site>/mcp`, resolved through the kernel's named roots
(`Roots.site("ai")`, `Roots.site("mcp")` today). Drishti AI itself reads **no path of its own**: the host passes the two absolute folders
in `AiSettings` (**new**). The resolved folders are shown on the admin screens. A bare relative path is refused.

### 9.2 Keys

| Key (kernel binding today) | Meaning | Default |
|---|---|---|
| `drishti.ai.enabled` | Master switch. While false no file is read and no model is called | false |
| `drishti.ai.dir` | The folder of provider files | site `ai` root |
| `drishti.ai.watch`, `drishti.ai.poll-ms` | How edits are noticed: `auto`, `poll`, `off`; poll interval | `auto`, 5000 |
| `drishti.ai.default-model` | Logical model used when a call names none | empty |
| `drishti.ai.policy.mask-redacted`, `mask-patterns`, `audit` | Masking and audit | true, none, true |
| `drishti.ai.policy.per-user-per-minute`, `per-user-per-day`, `cost-per-user-per-day` | Limits; 0 means none | 0 |
| `drishti.ai.policy.features.[name].roles`, `.per-user-per-minute` | Per feature | open to all signed-in users |
| `drishti.mcp.enabled`, `dir`, `watch`, `poll-ms`, `audit` | The MCP layer | false, site `mcp` root, `auto`, 5000, true |
| `drishti.mcp.server-roles`, `tool-roles`, `server-features` | MCP allow-lists | absent: every signed-in user |

These keep their names in the kernel. Drishti AI's settings are a plain record (`AiSettings`, `McpSettings`) that the host fills from
its own properties system: the kernel binds `drishti.ai.*` through Spring, Rupaka's standalone form binds a small file, a Python host
binds a dict or YAML. Nothing in the library reads a Spring property. This is why `AiProperties` and `McpProperties` stay in the kernel.

### 9.3 Secrets

* A key is `${NAME}`, read from the environment (or the host's secret reader through `HostServices`). A literal key is refused with a
  message that does not repeat it.
* A secret never appears in a log, an error, the audit record, a response of the admin endpoints or a test fixture. The scrubber removes every
  configured secret value from any text leaving the library.
* The server never writes a file that holds a secret and never rewrites a provider or MCP file: provider and server files are read-only
  inputs; edits are made by the operator, and the registry notices them. Admin screens that appear to edit a file are the host's affair and
  write nothing that Drishti AI reads back without the operator's file.

### 9.4 The one configuration document

The keys above and the provider and MCP file keys are described in a machine-readable schema in `config/schema/` (**new**: today the
documentation is hand-written in the admin guide and in the comments of the example files). The platform's single configuration document
(`CONFIGURATION.md`, generated and checked) includes Drishti AI's keys from this schema, and the admin UI's Help shows them. A test fails
when an example file uses a key the schema does not know, and when the schema lists a key no code reads.

---

## 10. Who consumes it, and how

```mermaid
flowchart TD
    R[Rachana: grammar, compiler, GenUI kit, eval tasks]
    E[Elements: JS libraries]
    L[Lake]
    AI[Drishti AI: providers, guards, MCP, tool packs, eval]
    K[Drishti framework: kernel and modules]
    RU[Drishti Rupaka: generated BI]
    G[GenUI kit and sample]
    AI --> R
    K -->|optional| AI
    RU -->|AiPort, optional| AI
    G -->|Python face, optional| AI
    K --> R
    K --> E
    K --> L
    RU --> R
    RU --> E
    G --> R
```

AI depends on Rachana (the tool pack and the eval tasks); nothing in Rachana, Elements or Lake depends on AI. The framework, Rupaka and the
GenUI sample each depend on AI as an optional dependency.

| Consumer | Face | How it uses Drishti AI | What it supplies |
|---|---|---|---|
| **Drishti framework** (kernel and modules) | Java | `AiHost.build(...)` once at start when `drishti.ai.enabled` or `drishti.mcp.enabled` is true. The kernel's controllers (`AiController`, the Ask bar, the BI copilot, the GenUI ask) call `LlmGateway` and `McpGateway`. A module that wants AI declares a dependency on the Drishti AI pin | `HostServices`: redaction list from `drishti.security.redact`, the audit sink, the user and role lookup, the data port for the Rachana pack; its own prompts |
| **Drishti Rupaka** | Java, both forms (module and standalone) | Through its `AiPort` (Rupaka's design, section 3.5 and 13): the same jar in both bindings. Prompts for passages and patches are Rupaka's; guards are shared | `AiPort` implementation over `AiHost`; the offer builder (names only); typed response contracts; audit via its store |
| **GenUI kit and sample** | Python | `drishti_ai.llm` for models, `drishti_ai.mcp` for a remote or local MCP server, `drishti_ai.toolpacks.rachana` for the five tools. The sample's `llm.py`, `mcpclient.py` and `redact.py` are deleted; `agent.py` keeps the sample's loop on top of the library; `mcp.py` becomes a thin mounting of the pack with the sample's mock data port | A data port over its mock bank (`views.py`), config (`config.yaml`) naming `model.provider` and `mcp.mode`, a board store |
| **Python console of the framework** | Python | **Open**: the framework's Python console is meant to reach AI through the server (`config/ai/server.yaml.example`, `type: server`), so it needs only a client of the server's AI API, not the providers. See question 15.2 | |

The consumer rule is the same everywhere: **the host owns features and prompts; Drishti AI owns calls, guards and tools.**

---

## 11. Versioning and compatibility

### 11.1 Its own versions

Drishti AI has its own repository (`github.com/drishti-platform/drishti-ai`), its own tags and its own semantic version. The first release
is **0.1.0** (**new**), made from the mechanical move, with the first pin in the Drishti release that performs the extraction. 1.0.0 comes
when the API of section 5 has been used by all three consumers for one release and the duplicates of 5.1 are gone.

### 11.2 The index row

`platform.yaml` lists repositories in install order. Today: `tools`, `rachana`, `lake`, `elements`, `engine`, `risk`, `drishti`, `genui`.
Drishti AI is added **after `rachana` and `lake` and before `engine` and `drishti`** (and before Rupaka when it is listed), because it
depends on Rachana and the framework depends on it:

```yaml
repos:
  ai:
    repo: drishti-ai
    build_dir: java
    install: true
    since: i10
```

and each release row names a tag for `ai`, for example `ai: v0.1.0`. `COMPATIBILITY.md` carries the same row and a column for the Drishti AI
version; `clone_all.py`, `build_all.py` and `make_bundle.py` read the file, so they pick the repository up without edits beyond the `since`
rule that already exists. Releases before i10 name no ref for `ai`, which the scripts already treat as "leave it out".

### 11.3 Pins

A user of Drishti AI **pins** a version: the framework and Rupaka by the index row for the release, the GenUI sample by a version in its
requirements (and its vendored copy, if it keeps one, with a recorded source tag). A pin changes only by a deliberate edit. A product
that needs a newer Drishti AI says so in its compatibility row.

### 11.4 Compatibility rows kept

| Row | Content |
|---|---|
| Drishti AI X with Drishti release Y | The tested pairings |
| Drishti AI X with Rachana A.B.C | The GenUI kit version the tool pack was built against |
| Drishti AI X mirrors sajha version S | The sajha design version whose abstractions the names follow, recorded when checked |
| Java 21 and Python 3.x | The floor. JDK 25 may not reach production, so the build stays on Java 21 |

---

## 12. Testing

### 12.1 Unit tests

The existing tests move and keep passing unchanged in the new modules: `LlmLayerTest` (registry, gateway, policy), `LLMContractTest` (the
sajha-style contract any provider must satisfy), `McpLayerTest`, `BaseMcpToolTest`, `ProviderSettingsFileTest`, `RetryRecoveryTest`
(HTTP 429, 5xx and network retries), `ProviderTlsTest` (a private CA and mutual TLS). New unit tests cover the new pieces: `AiHost` with
`HostServices` fakes, the schema-versus-code check (9.4), the secret scrubber, `cost-per-call-max`.

### 12.2 Provider contract tests with recorded fixtures

Each provider is tested against **recorded** request and response fixtures, so no network is needed:

* A fixture is a pair of files: the provider's request as Drishti AI sends it (with secrets removed) and the service's answer, one folder
  per provider per case (plain chat, streaming, tool call, error 429, error 5xx, malformed answer, embeddings).
* `HttpProvidersTest`, `HttpProvidersContractTest` and `AskModelContractTest` already run against `FakeLlmServer` (398 lines) and
  `StubServer`. Both fakes move to `drishti-ai-testkit` and read fixtures from disk.
* One contract suite runs against **all** providers: the same assertions on the canonical result (text, tool calls, usage, finish reason,
  stream chunks in order), so "a provider differs" cannot hide. A provider that cannot do a capability must declare it and the gateway must
  refuse the call.
* Recording fixtures is a separate tool (`tools/record_fixture`) that needs a live key and is run by hand; recorded files are reviewed for
  secrets before they are committed. Python runs the same fixtures through the same contract list.

### 12.3 Evaluation harness

The Rachana repository's `eval/` (`rachana_eval.py`, 553 lines, with `tasks/`, `fixtures/`, `replays/`, `heldout/`, `tests/`) judges
prose-to-screen quality with a mock model and record-and-replay. The Rupaka design says to extend it and never to build a second harness.
The move: the **harness code** (`rachana_eval.py` and its record and replay) comes to `drishti_ai.eval` and `drishti-ai-eval`; the **tasks
and the tier structure** for the Rachana grammar stay in Rachana, because they are about the grammar. Drishti AI's harness takes a task
directory as input. Rupaka's tiers (its section 20.3) are another task directory. The same replay files drive Java and Python.

A recorded run replays offline, deterministically and fast; a live run is opt-in, uses the owner's keys, and writes a new replay.

### 12.4 No network by default

* The default test run opens no outbound connection and needs no key. A guard test installs a socket deny list in the Python run and a
  local-only proxy in the Java run.
* Live tests (for example today's `SajhaMcpLiveTest`) are skipped unless a named environment variable is set, and they say so.
* Local server tests bind `127.0.0.1` on a free port only inside the test.
* All tests use temporary folders that they remove, and no test writes under the home folder or the repository root.

### 12.5 Where the load goes

Per the lane rules, lane runs are targeted (changed modules and their tests); the one full run is the drill. The repository has its own
small test suite and runs it locally within the machine's memory budget; no test needs more than a few hundred megabytes.

---

## 13. Migration: the i10 wave

The code move is an **early wave of Drishti i10**, and it is mechanical: behaviour does not change. It unblocks Rupaka's `AiPort` and the
GenUI kit's Python face.

### 13.1 Preconditions

* The Drishti AI repository exists with the layout of section 4 and a green empty build (this document's repository; the wave fills it).
* `platform.yaml` has the `ai` row and a pending release row (the scripts refuse a tag that does not exist, so the row is added with the
  tag at release time).
* The i10 wave plan names the Drishti AI wave before BI moves to Drishti Analytics, because the BI copilot uses the gateway.

### 13.2 Package rename or not

Recommendation: **keep the Java package `com.ash.drishti.ai` and the group `com.ash.drishti`** for the first release. The reasons: the move
stays a pure file move, every import in the server stays valid, the two-package duplicate is handled once (5.1) rather than together
with a rename, and the architecture rule already names this package. Artifact ids change (`drishti-ai` becomes the eight artifacts of 4.2)
and that is the only edit a consumer makes in its pom. A rename is a separate, later, mechanical step with its own release. Alternative and its cost: renaming now touches
about 20 server and test files in the framework and Rupaka's code from its first line. See question 15.1.

### 13.3 Steps

| Step | Work | Proof |
|---|---|---|
| 1 | Copy `kernel/drishti-ai` main and test sources into the Drishti AI modules **by `git mv`-equivalent copy with history noted in the commit message** (the kernel keeps its tree until step 5). Split by the table in 3.1 | The new modules compile |
| 2 | Add `drishti-ai-api` types for `AiHost` and `HostServices`; make `core` free of Spring and kernel classes | The one-way rule test passes (4.3) |
| 3 | Move the 22 and 2 example files, the schema (9.4) and the documentation sources | The config-versus-schema test passes |
| 4 | **Side-by-side proof.** The kernel builds twice in the lane: once against its own `kernel/drishti-ai`, once against the new artifacts through the BOM, and the framework's AI tests (`AiApiTest`, `BiAiTest`, the Ask tests, the GenUI ask tests) run on both. The responses of the endpoints `GET /api/v1/ai/models`, `POST /api/v1/ai/chat`, `GET /api/v1/admin/ai` and the MCP endpoints against the mock provider and mock MCP server are compared byte for byte for fixed inputs | Identical results; the two runs' test lists are equal |
| 5 | **Removal from the kernel.** Delete `kernel/drishti-ai`, the `<module>kernel/drishti-ai</module>` line and the managed `drishti-ai` dependency from the platform pom, the Spring AI and AWS entries that only it used, `config/ai` and `config/mcp` from the framework tree (they arrive with the product), and the rule `aiLayerDependsOneWay`. The server's pom depends on `drishti-ai-bom` and `drishti-ai-core` and `-mcp`, with providers on a runtime scope | The framework builds and its tests pass |
| 6 | Python: add `drishti_ai`; move the GenUI sample to it (delete `llm.py`, `mcpclient.py`, `redact.py`; keep `agent.py` as a client; turn `mcp.py` into a mount of the pack) | The sample's tests pass; its recorded trace for the standard question is unchanged |
| 7 | Rupaka binds its `AiPort` to the library (Rupaka's own wave) | Its `AiPort` contract suite passes on both bindings |
| 8 | Index: the `ai` row, `COMPATIBILITY.md`, `clone_all`/`build_all`/`make_bundle` pick it up; the framework's `HOW_IT_FITS` and documents list the product | `build_all` builds it in order |
| 9 | Documents: the admin guide's AI and MCP chapters become links to the product's generated reference; the settings catalogue reads the schema | The documents check passes |

The framework's drill after the wave is the one full run; the wave itself uses targeted tests (the proofs above) and a pre-drill review.

### 13.4 Order against other i10 work

Do the Drishti AI wave **early**, before the pivot and BI move to Drishti Analytics (the copilot touches both) and before Rupaka's
builders start on its AI-dependent sections. It does not wait for API 1.0 of the kernel, because the seam (3.3) is written against types that
live outside the kernel API.

### 13.5 The guard that the kernel no longer contains AI code

A new guard in the framework's architecture tests, with both a Java and a source-tree form:

1. **No AI package in the kernel.** An ArchUnit rule: no class in a kernel or server module declares a package starting with
   `com.ash.drishti.ai`, and no kernel or server class imports an HTTP model client, `org.springframework.ai..`, `software.amazon.awssdk.services.bedrock..`
   (or runtime) or an MCP client type except through `com.ash.drishti.ai.*` API types.
2. **No provider class names.** A source scan fails on a class in the kernel whose name ends in `Provider` and extends or implements
   `LLMProvider`/`LlmProvider`.
3. **No config in the kernel tree.** `config/ai` and `config/mcp` hold no `*.yaml.example` in the framework repository after the move.
4. **No second copy.** A scan of the GenUI sample and the console fails on a class or file that defines `LLMProvider`, `chat_completions_create`
   or an MCP initialise call (`"method": "initialize"` in a client) outside Drishti AI.
5. **Optional by rule.** A framework test starts the server with no AI configured and asserts: no `/api/v1/ai/*` model routes are listed as
   usable, no AI button, and the process opened no outbound connection (the same socket guard as 12.4).

The mirror guard in Drishti AI: it contains no Drishti kernel, server or console class (4.3).

---

## 14. Risks

| Risk | Likelihood | Effect | Mitigation |
|---|---|---|---|
| The "mechanical" move is not mechanical: hidden coupling between the kernel's server classes and the AI package beyond the imports | Medium | A larger wave | The inventory (3.3) lists every importing class; the side-by-side proof (13.3 step 4) catches the rest; steps 1 to 4 are a separate, reversible lane before the removal in step 5 |
| Two parallel Java type sets (`ai.*`, `ai.llm.*`) carried into a new product | Certain at first | Confusion, two ways | Deliberate: not merged in the move; retired in the first minor release with a shim (question 15.3) |
| The sajha mirror drifts (sajha is under active development in another session) | Medium | Names diverge | Record the sajha version checked (11.4); re-check at each Drishti AI minor release; mirror deliberately, not automatically |
| The Python face and the Java face drift | Medium | Different behaviour | One recorded-fixture contract list run by both; one schema for configuration |
| Heavy dependencies (AWS, Spring AI) leak into hosts that do not need them | Medium | Heap and build cost | Separate artifacts (4.3); runtime scope; a "no heavy jar when disabled" test for the framework |
| The Rachana tool pack couples AI to Rachana releases | Medium | Lock-step releases | The pack declares a Rachana compatibility range (11.4); the tools' behaviour stays in Rachana; the pack only binds it |
| Tool packs let a model do more than the user may | Low if followed | A security failure | Every tool runs as the calling user through allow-lists and row rules; inbound packs are off by default and need the owner's go (15.6) |
| Prompt or data leakage in an audit record, log or error | Low | Confidential data exposure | Audit records hold metadata only; one scrubber; a test greps every log line and audit record of a test run for a planted secret and a planted data value |
| Provider changes break a provider | High over time | A provider stops working | Recorded-fixture contract tests; a live opt-in suite run before each release; a provider is a patch-release fix |
| A pin forces an old Drishti AI on a consumer that needs a fix | Low | Delay | Patch releases on the pinned minor; the index allows a new row |
| Timing: the wave is large or conflicts with other i10 moves (BI to Analytics) | Medium | Slip | Do it early (13.4); the first release is packaging only |
| A model service is unavailable or slow while the product is "optional" | Medium | A feature fails | Timeouts, bounded retries, tally and a clear "AI unavailable" answer; no feature other than the AI one is affected |
| The kernel's Python console expects server-side AI only (question 15.2); a second Python client appears | Low | Duplicate | Resolve in 15.2 before step 6 |

---

## 15. Open questions and assumptions for the owner

### 15.1 Questions

1. **Package rename.** Keep `com.ash.drishti.ai` for the first release (recommended, 13.2) or rename in the move? The cost of renaming now is
   a wider edit in the framework and in Rupaka's first code.
2. **The Python console's AI path.** `config/ai/server.yaml.example` describes a console-only provider that delegates to the server, and a
   comment in `BaseMcpTool` names a console `core/ai/mcp_tool.py`. Neither the Python AI package nor `core/ai` exists in the `v2.9.11.i_9f`
   checkout (the console's AI use there is through the server's API). Should the console use the Python face's `type: server` client, or stay
   server-only? Until you say, this design treats the console as a consumer of the server's API, not of the library.
3. **The two Java type sets.** Retire `com.ash.drishti.ai.*` in favour of `com.ash.drishti.ai.llm.*` (sajha-style) in the first minor release
   (recommended), or in 0.1.0 itself, or never?
4. **Spring AI.** Drop `SpringAiOpenAiProvider` (the plain OpenAI-compatible provider covers the same wire), keep it as an optional artifact,
   or keep it in `providers`? Dropping removes a large dependency; the owner may have a reason to keep it.
5. **Where do feature prompts live?** The Ask, BI copilot and GenUI ask prompts stay in the kernel in this design. When the BI copilot moves
   to Drishti Analytics or Rupaka, should shared prompt-card machinery (hash, quoting) be offered by Drishti AI, as drafted in section 7?
6. **Inbound tool packs.** Approve the proposed `drishti-data` and `drishti-admin` packs, or only `rachana`? Inbound packs are the only
   place a model could act in Drishti on behalf of an outside agent.
7. **Evaluation tasks.** Confirm that Rachana's tasks and tiers stay in Rachana and only the harness code moves (12.3).
8. **First version number.** 0.1.0 and a 1.0.0 only after the duplicates are gone (11.1), or begin at 1.0.0 because the code is in production
   use?
9. **sajha pin.** Which sajha version is the mirror's baseline (11.4)? Sajha is changing; the owner has the context.
10. **Sample's vendored copies.** The GenUI sample vendors Rachana into `vendor/`. Should it vendor the Drishti AI Python package the same way
    (no network, no install), or install it from a wheel the owner builds?

### 15.2 Assumptions made

* The extraction code lives in Drishti i10 and this repository holds only the design until then; the status line says so.
* "Mechanical" means classes keep their behaviour, names and package; only artifacts and packaging change.
* Rachana (the GenUI kit) keeps owning the behaviour of the Rachana tools and the grammar-specific evaluation tasks.
* The kernel keeps its controllers and feature prompts; the library is invoked through `AiHost`.
* Drishti AI adds no listener and no UI; hosts mount and draw.
* Python needs no third-party package on the basic path, and the product never creates an environment or installs anything.
* Line counts are from the `v2.9.11.i_9f` checkout (main code of `kernel/drishti-ai`: 6,662 lines; with its tests, 9.4K; the broader figure
  in the Rupaka design, about 10.7K, includes the configuration and MCP parts and their examples).
* The Rupaka design's names (`AiPort`, the "Offer" and the prompt card) are consistent with this document and are not redefined here.
