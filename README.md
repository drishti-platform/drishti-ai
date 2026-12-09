<!-- Copyright (c) 2026 Ashutosh Sinha. Proprietary. All rights reserved. -->

# Drishti AI

Drishti AI is the platform product that holds all AI and MCP code of the Drishti family: model providers and models, the guards around
every call (masking, budgets, role and rate limits, audit), the MCP client and the Drishti tool packs, and the evaluation harness. It has
Java and Python faces, its own repository and its own versions, and it sits beside Rachana, Elements and Lake. Rachana and Elements stay
the bedrock; Drishti AI is built on them, not the other way round.

Its users are the Drishti framework (kernel and modules), Drishti Rupaka (generated BI) and the GenUI kit and sample.

**AI is optional by rule.** Every product starts with no AI configured. Absence turns the AI features off and nothing else.

## Status

Design. The code does not live here yet: today it is in the Drishti kernel (`kernel/drishti-ai`, `config/ai`, `config/mcp`).
The extraction is planned as an early wave of Drishti i10 and is a mechanical move.

## Documents

| Document | What it is |
|---|---|
| [docs/DESIGN.md](docs/DESIGN.md) | The design: scope, inventory of what moves, module layout, API, guards, MCP, configuration, consumers, versioning, testing, migration, risks, open questions |

## Licence

See [LICENSE](LICENSE).
