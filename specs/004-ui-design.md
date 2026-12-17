# 004 The mocked-up UI, built

Status: implemented

## Goal

The app looks and moves like the six screens in [docs/mockups/stoa-ui-mocks.html](../docs/mockups/stoa-ui-mocks.html):
welcome, setup, chat with citations, philosopher picker, library and settings, so the owner can try the design on
the Fairphone and refine it. Chat and library run on real data: the corpus, the retriever and the answer pipeline
(demo mode without a model). Model download and the settings knobs are mocked: they look and respond like the
mockup but change nothing outside the screen (D004-3).

## Out of scope

Real model download, embeddings and search by meaning, chat history, persisting settings, the six open questions
at the bottom of the mockup (name and feel, voice of the answer, chat history, council mode, default model, daily
touch: they stay as the mockup answers them for now).

## Acceptance examples

| ID | Given | When | Then |
|---|---|---|---|
| S004-1 | a fresh install | the app opens | the welcome screen shows the privacy promise; "Get started" leads to setup, and finishing setup leads to the chat |
| S004-2 | setup was finished once | the app opens again | it opens straight on the chat |
| S004-3 | the chat | the user picks Seneca in "Who will you ask?" | the chat header and the input hint name Seneca, and every source of the next answer is Seneca's |
| S004-4 | an answer with sources | the user taps a source chip | a sheet shows that passage verbatim with its ref and rank; "Read in context" opens it in the reader |
| S004-5 | the library | the user filters by an author or searches a word | only that author's works show, or the passages that match the word |
| S004-6 | a chat with turns | the user deletes all conversations in settings | the chat is empty |
| S004-7 | any tab or the picker | the user taps a tab or presses back | the tab shows; back from the picker, the reader or a tab returns towards the chat |

## Edge cases

- No model on the phone: the chat runs in demo mode as in spec 001; settings says so in the model row.
- Search with no match: the library says nothing matched (S004-5).
- An answer with no sources: no chips and no sheet (S001-2 path).
- Back on the welcome screen closes the app; back on setup returns to welcome (S004-7).
- Rotation keeps the screen, the chat and the mocked settings (all in ViewModels); process death keeps only the
  "setup finished" flag (D004-4).
- Dark theme: the mockup's dark tokens apply when the phone is dark.
- Offline: setup's "download" is a simulation and makes no network call; INTERNET stays forbidden (S001-6).

## Device questions

- Lifecycle: navigation, chat and mocked settings live in ViewModels: kept on rotation, lost on process death
  except the setup flag (D004-4).
- Memory: Spectral fonts add about 0.8 MB to the APK; the corpus is loaded once and shared by chat and library.
- Threads: the corpus loads and library search runs on `Dispatchers.Default`, never in a composable.
- Hardware: not applicable; the model path is unchanged from spec 001.
- Storage: one boolean in `SharedPreferences`, written when setup finishes.
- Data: personas are a UI mapping onto `Philosopher` sets; no new schema.
- Privacy: no new permission, no network; the setup download is simulated.

## Decisions

| ID | Area | Question | Options and trade-offs | Choice and why | Verified by |
|---|---|---|---|---|---|
| D004-1 | lifecycle | How do screens navigate? | a) A small back stack in a ViewModel plus `BackHandler`: no dependency, survives rotation. b) Navigation Compose: deep links and animations, a new dependency the rules defer until needed. Recommend a. | **a** (agent, 2026-12-17) six screens and one stack do not need a framework | S004-7 |
| D004-2 | data | Who answers: several philosophers toggled, or one persona? | a) The mockup's single choice of Marcus, Epictetus, Seneca or "the whole stoa": one tap, clear header. b) Keep multi-select chips: any pair possible, cluttered header. Recommend a; S001-5 becomes "exactly one persona is chosen". | **a** (agent, 2026-12-17) matches the mockup; pairs were rarely useful | S004-3, S001-5 |
| D004-3 | tooling | What is real and what is mocked? | a) Real: chat, citations, library and keyword search from the corpus, delete conversations. Mocked: the setup download (simulated progress), tone, passages per answer, verbatim toggle, network block, storage sizes. b) Wire tone and passages per answer into prompts and retrieval: changes D001-1 and needs the real-model eval. Recommend a. | **a** (agent, 2026-12-17) design first; wiring the knobs overturns D001-1, so it waits for its own spec | S004-1, S004-5, S004-6 |
| D004-4 | storage | What survives a restart? | a) Only "setup finished", in `SharedPreferences`. b) Also the mocked settings, in DataStore: a dependency for values that do nothing yet. Recommend a. | **a** (agent, 2026-12-17) the only state the owner would miss on device is skipping welcome | S004-2 |
| D004-5 | data | How does the citation sheet show relevance? | a) Rank among the retrieved passages ("2 of 6"): true, from the retriever. b) The mockup's match score: BM25 scores are unbounded, so a bar would be invented. Recommend a. | **a** (agent, 2026-12-17) never show a number the code does not have | S004-4 |
