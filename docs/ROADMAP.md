<!-- Copyright (c) 2026 Ashutosh Sinha. Proprietary. All rights reserved. -->

# Drishti AI: roadmap

Items designed but not built. Each one says what it is for, how it is built and how it is judged.

## A local model that answers in Sutra

**Why.** Many banks and public bodies cannot send questions or data to an outside AI service. A model that runs inside the
installation makes GenUI usable there, with nothing leaving the machine. Sutra is a narrow target (one grammar, a fixed set of panel
kinds, a fragment library), which suits a small model, and nothing a model writes ever runs: Rachana checks each Sutra and Elements
only draws what passed.

**Built.** The local provider profile (`config/ai/sutra-local.yaml.example`, off as shipped), the weights lock and answers held to a
schema are in the product ([DESIGN.md](DESIGN.md) section 3). Drishti uses them in two places: Ask's direct profile (one answer per question)
and a local-model application (L1 only, one page at a time over a plan the server makes from a recipe, off unless the ship rule passes on the
held-out numbers for that very model; Drishti's GENUI_GUIDE.md section 3). The measured stages below are not done.

**Shape.** The local model sits behind the same provider interface as `ollama`, `vllm` and `lmstudio`, so GenUI behaves the same whichever
model answers. Optional and off by default, like every outside service.

**Stages.** Each stage is decided by the numbers of the one before.

1. **The test set.** 300 to 500 real questions, each with the Sutra it should produce, across the panel kinds and the fragment
   libraries. A run scores every answer by the Rachana compiler (valid or not), by the checked meaning (right data, scope and measure)
   and by drawing it. The same set measures today's outside models, so every later choice is compared on one scale.
2. **A small open model without training.** Its output is constrained to the Sutra grammar, so it can only write valid Sutra; the
   fragments that match the question are given as examples; a compiler error goes back to the model for one more attempt. Measured on
   the test set against the outside models.
3. **Training, only if stage 2 falls short.** A light fine-tune on question-to-Sutra pairs made from the fragments and kept only when
   the compiler accepts them. The pairs and the fine-tune are rebuilt from the fragment libraries whenever the language changes, so the
   model follows the grammar it is shipped with.

**Constraints.**
- Weights and runtimes come from the platform's own artefact store, never from a public registry at install time.
- Runs on a CPU-only machine at a stated speed; a GPU is optional.
- The model is pinned to a Sutra language level; Rachana refuses an answer written for another level.
- Every answer carries which model and which fragments produced it, for the explain trail.

**Judged by.** Share of answers that compile, share whose meaning is right, time to answer on a CPU-only machine, and the gap to the
best outside model on the same test set.
