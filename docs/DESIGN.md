<!-- Copyright (c) 2026 Ashutosh Sinha. Proprietary. All rights reserved. -->

# Drishti AI: design

How Drishti AI is built and why. What it holds, the two modules, the call path and its guards, configuration, and how a host uses it.
What is wanted but not built is in [ROADMAP.md](ROADMAP.md); the build and layout are in the [README](../README.md).

## 1. Purpose and rules

Drishti AI holds the AI and MCP code every Drishti product shares: model providers, the guards around every model call, and the MCP client
with its registry and gateway. A host (the Drishti framework, Rupaka, the GenUI kit) compiles against one small API and gets the rest by
configuration.

| Rule | Meaning |
|---|---|
| AI is optional | Every product starts with no AI configured. With the implementation absent, or `enabled` false, no file is read, no model is called, and AI features answer "AI is not configured"; nothing else changes |
| One way per job | one provider abstraction, one gateway for model calls, one gateway for MCP calls, one policy; there is no second path around the guards |
| Control flow only | a model never returns data the host trusts: the offer goes in masked, a typed answer comes out, and what a model writes is checked by the feature that asked (for GenUI, Rachana checks every Sutra before anything is drawn) |
| Files are read-only inputs | provider and server files are written by the operator; the library never writes or rewrites one |
| No secrets in files, logs or audit | a key is `${NAME}` read from the environment or the host's property reader; a literal key is refused without being repeated; the audit record never holds a prompt, an answer or a row |
| The library reads no path of its own | the host hands over the two absolute folders |

## 2. Modules

| Module | Holds | Depends on |
|---|---|---|
| `drishti-ai-api` (`com.ash.drishtiplatform.ai.api`) | the types and interfaces a host compiles against: chat, embedding and tool types, `LlmProvider`, `LlmRegistry`, `LlmGateway`, `LlmPolicy`, `McpClient`, `McpRegistry`, `McpGateway`, `CallContext`, `CallTally`, `LlmException`, and `AiRuntime` with its AI-off stand-in; the canonical model types and factories in `api.llm` | the JDK |
| `drishti-ai` (`com.ash.drishtiplatform.ai`) | the implementation: the providers, the shared HTTP layer, the registries, the default gateways and policy, `PromptMasker`, the file loaders, the MCP clients, `DefaultAiRuntime` | `drishti-ai-api`, the plugin API and kit, Drishti Tools (settings, net, concurrent), Jackson, the AWS SDK (Bedrock), Spring AI (the `openai` type) |

A host that wants no AI leaves `drishti-ai` off its class path (the framework builds without it with `-Ddrishti.ai.skip=true`):
`AiRuntime.open(settings)` then returns an AI-off runtime whose registries are empty and whose calls fail with `LlmException.Kind.NOT_FOUND`.
The implementation, the providers and the MCP clients are found by `ServiceLoader` (`AiRuntime.Factory`, `ProviderFactory`, `McpClientFactory`);
a host may add its own factories in `AiRuntime.Settings`.

## 3. Providers

One YAML file per provider in the provider folder; `type:` picks the factory, `enabled:` defaults to off in the examples. The shipped types:

| Type | Provider |
|---|---|
| `anthropic`, `azure_openai`, `bedrock`, `cohere`, `gemini`, `ollama`, `mock` | one implementation each (Azure signs in with Entra through a token source) |
| `openai` | the Spring AI OpenAI adapter |
| `openai_compatible`, `groq`, `together`, `fireworks`, `deepseek`, `xai`, `openrouter`, `perplexity`, `huggingface`, `vllm`, `lmstudio`, `mistral` | one OpenAI-compatible implementation; the named types carry a preset (base URL, models) from the catalogue |

Common keys: `name`, `type`, `enabled`, `base-url`, `api-key` (`${ENV}`), `timeout`, `retries`, `default-model`, `models` (a name, the model id,
`capabilities` such as `chat` and `tool-calls`, `kind: embedding`), and the shared `tls` and `proxy` blocks of the connectors. A file with a
problem is reported by name in the registry (`fileErrors()`) and the others still load. The registry reloads on request (`reload()`), keeps a
retry board for providers that failed and `retryNow()`, and answers `chat(ref)` and `embedding(ref)` for a `provider/model` reference. The
example of every type is in `config/ai/*.yaml.example` (copy without `.example`). Two more files there are for a use, not a type:
`ask_model.yaml.example` (the model of the Drishti command bar, an `openai_compatible` service) and `server.yaml.example`
(the console only: it delegates every call to the Drishti server's AI API; the server itself has no such type).

**Answers held to a schema.** A chat request may carry `responseSchema` (a JSON Schema as text) and a `seed`. A model that lists the capability
`json-schema` (`JSON_SCHEMA`) is sent the schema: Ollama in `format`, the OpenAI-compatible family as `response_format` `json_schema` (strict); the
mock answers a sample that follows it. A model without the capability is refused at the gateway. A model's own capability list decides: the provider
grants nothing on its own, and the catalogue flags only the models measured with a schema (the Qwen3 models on Ollama).

**The local Sutra model.** `config/ai/sutra-local.yaml.example` is one provider file for a model server on the bank's own machine or network
(Ollama by default; any type above serves): off as shipped, `catalogue: false` (only the two models it lists), `think: false`, a fixed context
(`num-ctx`), a short `keep-alive`, and two logical models at temperature 0 with `json-schema`: `sutra-gpu` (the larger model, a GPU of 8 GB or more)
and `sutra-cpu` (the smaller one, no GPU). Drishti never fetches or ships weights: the operator places them on the model server once, by a pull where
the internet is allowed, or in an air-gapped site from the GGUF file with `config/ai/sutra-local.Modelfile.example` (`ollama create <id> -f ...`).
`config/ai/sutra-local.weights.lock` names the reference weights (id, model-layer sha256, size, licence) the evaluation numbers are measured with;
compare it with what the model server holds. The model names, the address and the decoding are settings of this file, never code. Two Drishti features call the local model through this file:
Ask's direct profile and the local-model application (`drishti.genui.local-app.*`: the server plans the pages from a recipe, the model writes one page at a
time held to that page's answer schema, the server compiles the whole draft, and one request has a call cap, a total deadline and a per-node limit:
`rounds`, `deadline-seconds`, `concurrent`). Both are off until switched on, and the application also until its ship rule passes on a measured held-out run.

## 4. The call path and its guards

Every model call goes through `LlmGateway`, and so through `LlmPolicy.before` and `after`.

| Guard | What it does |
|---|---|
| Masking | `PromptMasker` masks, in every prompt, the fields the host names (`redactedFields`, from the security redaction list) and any regular expression in `mask-patterns` |
| Roles per feature | a feature's `roles` list; a feature not listed is open to every signed-in user |
| Rate limits | `per-user-per-minute`, `per-user-per-day`, and a per-feature minute override; 0 means none |
| Budget | `cost-per-user-per-day` in the unit of each model's prices; a model with no prices is free and never capped |
| Capabilities | a model declares `chat`, `tool-calls`, `streaming`, `json-mode`, `json-schema`, embeddings; a call it cannot serve is refused at the gateway |
| Audit | one record per call, metadata only, to the host's sink (`llmAudit`); never the prompt, the answer or a row |
| Tally | per provider and per MCP server: calls, failures, last ok, last failure, last error, for the host's admin screens |

Failures are `LlmException` with a `Kind` (`CONFIG`, `NOT_FOUND`, `UNSUPPORTED`, `POLICY`, `RATE_LIMITED`, `TIMEOUT`, `FAILED`); the host maps
them once at its edge. The policy keys are those of `PolicySettings`.

## 5. MCP

A server file in the MCP folder names a `transport` (`streamable-http`, the default; `mock`), a `url`, `headers` (`${ENV}` values), a `timeout`,
`enabled` and `allowed-tools` (empty: every tool the key can see; list the few a feature needs). `McpGateway` is the one path to a tool or
resource: `tools(ctx, server)`, `callTool(ctx, server, tool, args)` and `readResource(ctx, server, uri)`, under the same masking of arguments and
the same audit (`mcpAudit`), with roles per server and per tool and features per server (`McpGateway.Settings`). `BaseMcpTool` is the base a tool
pack extends. The framework's MCP live feeds call through this gateway, so allow-lists, budgets and audit apply to a feed as to any call.
Examples: `config/mcp/*.yaml.example`.

## 6. Configuration

The host fills `AiRuntime.Settings` from its own properties; the library reads no Spring property. The keys the framework binds:

| Key | Meaning |
|---|---|
| `drishti.ai.enabled` | master switch; while false no file is read and no model is called |
| `drishti.ai.dir`, `drishti.ai.default-model` | the provider folder; the model used when a call names none |
| `drishti.ai.policy.*` | `mask-redacted`, `mask-patterns`, `audit`, the limits, `features.<name>.roles` |
| `drishti.mcp.enabled`, `drishti.mcp.dir` | the MCP switch (needs `drishti.ai.enabled` too) and its folder |
| `drishti.mcp.server-roles`, `tool-roles`, `server-features` | MCP allow-lists |

The keys' defaults and descriptions are in the framework's generated configuration document, not repeated here.

## 7. Who uses it

The Drishti framework (its kernel compiles against `drishti-ai-api`; its executable jar carries the implementation), Drishti Rupaka (generated
BI), and the GenUI kit and sample. The Rachana tool pack stays with the GenUI kit (Rachana's `tools/sajha`), and the Sutra test set with
Rachana (`eval/`); a tool pack registers its tools on this repository's MCP registry.

## 8. Testing

Unit and contract tests run with no network: a fake model server and a stub MCP server stand in for the outside services
(`FakeLlmServer`, `StubServer`), and the provider contract tests run each provider against recorded wire shapes. Tests that need a live SAJHA
MCP server (`SajhaMcpLiveTest`) run only when `DRISHTI_SAJHA_MCP_URL` names one. `cd java && ./mvnw clean verify` runs everything that needs no outside service.
