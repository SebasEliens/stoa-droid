# 003 Model isolation and memory cap

Status: draft

## Goal

A crash in the model's native code (LiteRT-LM, the GPU driver) never takes the app down. The model uses at most
about 2 GB of RAM, which leaves room for voice (whisper.cpp and local TTS) within the 2.5 GB MVP limit.

Today, [StoaApp.kt](../app/src/main/kotlin/dev/stoa/droid/StoaApp.kt) catches Kotlin exceptions from the GPU
load and falls back to the CPU (D001-4). A native crash (SIGSEGV or abort in C++) is not an exception: Android
kills the whole process, the chat disappears, and the next launch tries the GPU again and crashes the same way.
No limit on the model's own memory exists either: only the 2.5 GB peak for the whole app.

## Out of scope

Voice itself, model download, model swap, chat persistence across the death of the UI process (D001-5 stays).

## Acceptance examples

| ID | Given | When | Then |
|---|---|---|---|
| S003-1 | the model crashes natively while loading on the GPU | the user asks a question | the app stays open and the answer comes from the CPU backend |
| S003-2 | the GPU load crashed on an earlier run | the app starts again and the user asks | the model loads straight on the CPU, with no second GPU attempt |
| S003-3 | the model crashes natively while it streams an answer | the stream stops | the partial answer stays, a short notice says it was cut off, and the chat is kept |
| S003-4 | the model crashed in S003-3 | the user asks again | the model reloads and answers |
| S003-5 | Android killed the model while the app was in the background | the user returns and asks | the chat is still there; the model reloads and answers |
| S003-6 | the model loaded on the Fairphone | a question with the longest prompt the app builds is answered | the model's memory stays at or below the cap (D003-3) |
| S003-7 | a prompt plus answer longer than the token limit (D003-4) | the answer is generated | it ends cleanly at the limit, and quotes are still verified; nothing crashes |

## Edge cases

- The model crashes on the CPU too: S003-3's notice, then demo mode (the best passage, as with no model), with no
  endless restarts. How many retries is part of D003-6.
- A crash marker written before a GPU load, but the phone dies or reboots mid-load: the next start reads it as a
  crash and uses the CPU. A false positive costs speed, not correctness.
- The model file or app version changes after a GPU crash: see D003-2.
- Two questions while the model reloads: the second waits for the same load, it does not start a second one.
- The bench measures one process today; with two, peak memory is the sum of both (S003-6, D003-3).
- Robolectric cannot start a second process: JVM tests drive the fallback logic through a fake; the real process
  boundary is checked on the phone (D003-8).

## Device questions

- Lifecycle: if the model runs in its own process (D003-1), Android can kill that process alone. The UI process,
  the ViewModel and the chat survive; the next question reloads the model (S003-5).
- Memory: measured 28 Nov (Gemma 3 1B int4, GPU): 453 MB GPU memory and ~350 MB native heap, all private. The
  KV cache grows with `maxNumTokens`, which `EngineConfig` (litertlm 0.20.0) exposes. A separate process adds
  roughly 30 to 60 MB of runtime overhead. Android cannot hard-limit native memory in a process, so the cap is
  measured and gated, not enforced by the OS (D003-5).
- Threads: the model load and generation stay off the main thread (D001-7). Over IPC, the stream of tokens
  arrives on a Binder thread and is handed to a coroutine.
- Hardware: GPU first, CPU after a GPU failure or crash (refines D001-4). A crash marker remembers the failure
  (D003-2).
- Storage: one small marker (a few bytes in `SharedPreferences` or a file) written before a GPU load and cleared
  after it succeeds. A crash between the two leaves the marker, which is what we want.
- Data: the marker records the app version and the model file's name and size, so a change can reset it.
- Privacy: no change. IPC stays inside the app (a non-exported service); no new permissions (S001-6).

## Decisions

| ID | Area | Question | Options and trade-offs | Choice and why | Verified by |
|---|---|---|---|---|---|
| D003-1 | hardware | How does a native crash stay out of the UI? | a) Crash marker only: tiny change, but the first crash still kills the app and the chat. b) Model in its own process (`android:process=":llm"`, a bound service): a crash kills only that process, the UI recovers; costs IPC code, ~30-60 MB, and a harder test setup. c) Both: b keeps the app alive, a stops a GPU crash repeating on every load. Recommend c. | **c** (owner, 2026-12-02) as recommended: a separate process keeps the app alive, the marker stops a GPU crash repeating | S003-1, S003-2, S003-3 |
| D003-2 | hardware | After a GPU crash, when is the GPU tried again? | a) Never on this install: simplest, may keep a slow CPU after a fixed driver. b) When the app version or the model file changes: retries exactly when something could have fixed it. c) After N days: retries blindly, can crash again. Recommend b. | **b** (owner, 2026-12-02) as recommended: retry the GPU only when the app version or model file changes | S003-2 |
| D003-3 | memory | What does the 2 GB cap measure? | a) PSS of the model process (with a separate process): one clean number, includes GPU memory. b) Native heap plus GPU memory in the one app process: works without D003-1 b, but harder to separate from the UI. c) Whole-app PSS at 2 GB: simpler, but squeezes voice instead of the model. Recommend a, and keep the 2.5 GB whole-app limit. | **a** (owner, 2026-12-02) as recommended: PSS of the model process, and the 2.5 GB whole-app limit stays | S003-6, bench |
| D003-4 | memory | What token limit (`maxNumTokens`, which sizes the KV cache)? | a) 1024: least memory, may cut answers to 6 retrieved passages. b) 2048: fits today's prompt and a short answer. c) 4096: room for conversation memory later, about twice the KV cache of b. Recommend: measure b and c on the Fairphone first, then choose the largest that fits D003-3. | **measure b and c on the Fairphone, then the largest that fits D003-3** (owner, 2026-12-02) as recommended | S003-6, S003-7, bench |
| D003-5 | memory | How is the cap enforced? | a) Bench gate only (V8 fails above 2 GB): no runtime code. b) Also at runtime: check `ActivityManager.MemoryInfo` before loading, and pick a smaller token limit or the CPU when memory is short: safer on a loaded phone, more code to test. Recommend a now, and b with the voice spec. | **a** (owner, 2026-12-02) as recommended: bench gate now; runtime checks come with the voice spec | bench |
| D003-6 | lifecycle | After the model process dies, what does the app do? | a) Keep the partial answer and a notice, reload lazily on the next question; after 2 crashes in a row, demo mode until the app restarts. b) Retry the same question once automatically: friendlier, but can crash again straight away. Recommend a. | **a** (owner, 2026-12-02) as recommended: keep the partial answer, reload lazily, demo mode after 2 crashes in a row | S003-3, S003-4 |
| D003-7 | lifecycle | When does the model reload after Android kills it in the background? | a) Lazily, on the next question: no work for a user who never asks, a few seconds' wait. b) Eagerly, on return to the app: answer ready sooner, wastes RAM and battery when the user only reads. Recommend a (consistent with D001-6). | **a** (owner, 2026-12-02) as recommended: reload lazily on the next question, consistent with D001-6 | S003-5 |
| D003-8 | tooling | How are the crash paths tested? | a) JVM tests with a fake model service that can be told to "die", for S003-1 to S003-5 and S003-7. b) Plus an instrumented test on the phone that kills the real `:llm` process (`Process.killProcess`) and a debug-only switch that aborts natively during load. Recommend a and b. | **a and b** (owner, 2026-12-02) as recommended: fake-service JVM tests plus one phone test that kills the real process | S003-1, S003-3, device |
