<!-- Copyright (c) 2026 Ashutosh Sinha. Proprietary. All rights reserved. -->

# Drishti AI

Drishti AI is the platform product that holds all AI and MCP code of the Drishti family: model providers and models, the guards around
every call (masking, budgets, role and rate limits, audit), the MCP client and the Drishti tool packs, and the evaluation harness. It has
Java and Python faces, its own repository and its own versions, and it sits beside Rachana, Elements and Lake. Rachana and Elements stay
the bedrock; Drishti AI is built on them, not the other way round.

Its users are the Drishti framework (kernel and modules), Drishti Rupaka (generated BI) and the GenUI kit and sample.

**AI is optional by rule.** Every product starts with no AI configured. Absence turns the AI features off and nothing else.

## Status

Version 0.9.0 (pre-1.0), released with Drishti i10a (`v2.9.11.i_10a`). The Java code is here: `java/drishti-ai-api` (the types and interfaces the framework compiles against) and `java/drishti-ai` (the providers, guards and MCP clients), group
`com.ash.drishtiplatform.ai`, package `com.ash.drishtiplatform.ai`; build with `java/mvnw` (Drishti Tools 1.2.0 and Drishti API 0.9.0 are installed first). `config/ai` and `config/mcp` hold the example provider and MCP server files.
The framework carries no copy: its server compiles against `drishti-ai-api`, and its executable jar carries the implementation unless it is built with `-Ddrishti.ai.skip=true`; without it AI answers `DRS-4019` ("AI is not configured").
What comes before 1.0 is in [docs/DESIGN.md](docs/DESIGN.md) (the evaluation harness and the Python face are designed there and not part of 0.9.0). The release notes are [CHANGELOG.md](CHANGELOG.md).

## Documents

| Document | What it is |
|---|---|
| [docs/DESIGN.md](docs/DESIGN.md) | The design: scope, inventory of what moves, module layout, API, guards, MCP, configuration, consumers, versioning, testing, migration, risks, open questions |

## Licence

See [LICENSE](LICENSE).
