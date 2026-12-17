---
name: eval
description: Run the stoa-droid golden-set eval (retrieval hit@8, citation accuracy, exact-quote rate) and compare it with the committed baseline. Use after changing retrieval, prompts, quote parsing or the corpus, or when the user asks for /eval.
---

# Eval

Two gates, same golden set, same ratchet:

| Mode | Command | Writes | Baseline | Allowed drop |
|---|---|---|---|---|
| fake LLM (CI, validate) | `./gradlew -q :tools:eval:run` | `build/reports/eval.json` | `metrics/eval.json` | none |
| real model, greedy (on the Mac) | `./gradlew -q :tools:eval:run -Preal=/path/model.litertlm` | `build/reports/eval-real.json` | `metrics/eval-real.json` | one case's worth (1/cases) |

1. Run the fake eval. For a change to prompts, retrieval or the model, also run the real gate. Ask the user for the
   model path, and never copy model files into the repo. The real run samples greedily (temperature 0, top-k 1,
   seed 0) on the CPU and needs a JDK 25+ (litertlm-jvm is built for Java 25). Gradle matches the major version
   exactly, so pass `-PrealJdk=<major>` when 25 is not the one installed (e.g. `-PrealJdk=27`). It takes minutes,
   so report the wall time.
2. The run fails, and names the metric, when a metric falls below its baseline by more than the allowed drop.
   If there is no `metrics/eval-real.json` yet, the real run passes and prints `NOTE: no baseline`.
   Both runs also check the git history of both baseline files: no committed version may lower a metric or the
   case count unless its commit has a `Baseline-lowered: <reason>` trailer. The fake run checks the history of the
   real baseline too, so CI guards it without the model.
3. Report in a few lines: each metric old -> new, the two MVP targets (ok / not yet), and the questions
   marked `MISS` or with wrong citations.
4. Metrics improved and the change is intended: copy the report over its baseline
   (`cp build/reports/eval.json metrics/eval.json`, or `eval-real.json` for the real run) and commit it with the
   change. A new or raised real baseline is the owner's call: say so in the PR. Never lower a baseline or edit
   `eval/golden.jsonl` to make a change pass; golden-set edits are their own commit with a reason.

`eval/golden.jsonl` is owner-only (a hook blocks Edit/Write on it). To add a case, propose it in chat as a JSON
line in the file's format (`{"q": "...", "expect": ["Enchiridion 1"]}`); only the owner adds it.
