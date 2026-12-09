<!-- Copyright (c) 2026 Ashutosh Sinha. Proprietary. All rights reserved. -->

# Drishti AI

Drishti AI is the platform product that holds all AI and MCP code of the Drishti family: model providers and models, the guards around
every call (masking, budgets, role and rate limits, audit), the MCP client and the Drishti tool packs, and the evaluation harness. It has
Java and Python faces, its own repository and its own versions, and it sits beside Rachana, Elements and Lake. Rachana and Elements stay
the bedrock; Drishti AI is built on them, not the other way round.

Its users are the Drishti framework (kernel and modules), Drishti Rupaka (generated BI) and the GenUI kit and sample.

**AI is optional by rule.** Every product starts with no AI configured. Absence turns the AI features off and nothing else.

## Status

Wave W1 of Drishti i10, in progress. The Java code is here: `java/drishti-ai` (group `com.ash.drishtiplatform.ai`, package
`com.ash.drishtiplatform.ai`, version 0.1.0-SNAPSHOT; build with `java/mvnw`), imported with its history from the framework's
`kernel/drishti-ai`, plus `config/ai` and `config/mcp`. The framework still carries its own copy until its server reaches AI through a port.

## Documents

| Document | What it is |
|---|---|
| [docs/DESIGN.md](docs/DESIGN.md) | The design: scope, inventory of what moves, module layout, API, guards, MCP, configuration, consumers, versioning, testing, migration, risks, open questions |

## Licence

See [LICENSE](LICENSE).
