# Provenance

Vendored 2026-12-20 by the maintainer's order: this set is part of
the project (see the "Project skill set" section in AGENTS.md), not
an external extra. Licences were verified against each source
repository's own licence file at vendoring time, and every vendored
file is byte-identical to the pinned revision.

| Skills | Source | Revision | Licence |
|---|---|---|---|
| kotlin-api-design, kotlin-concurrency-and-flow, kotlin-control-flow, simplify-changes | https://github.com/chrisbanes/skills | 63bde7b55e7b7ea72bdb34b3c5be22264b026506 | Apache-2.0 (LICENSE.chrisbanes-skills) |

Update by re-vendoring from upstream and bumping the revision here;
do not edit a vendored skill in place — local adaptations belong in
AGENTS.md or in a project-owned skill under a different name.

Selection notes (audit of this project's real stack, 2026-12-20):
EverTranslator is a legacy Android Views app in Kotlin — XML
layouts, Material Components, LiveData/ViewModel, Navigation,
DataStore — with coroutines in 27 source files and StateFlow in its
view models and the floating-state manager. The set keeps only what
fits that stack. Deliberately excluded from the same source:
compose-animations, compose-component-design,
compose-focus-navigation, compose-performance,
compose-state-and-effects and compose-ui-testing-patterns (this
project has no Compose UI at all); gradle-run (this project's
`gauntlet.sh` and its documented local build wrapper govern Gradle
execution more strictly); changelog (there is no CHANGELOG.md here —
`NOTICE.md` and the fleet release-notes standard govern change
documentation); grounded-writing (a personal style model, not a
project standard); android-benchmark-comparison (no benchmark
harness in this project); release-kotlin-library (this is an app,
not a published library); and the agent-orchestration skills
(delegation, implement-with-subagents, lead-task, orchestrate,
shepherd, to-plan, sharpen, model-guidance-watch), which are not
project-stack skills. The fleet's other vendoring sources were
surveyed and hold nothing for this stack: antfu/skills,
capawesome-team/skills, hairyf/skills, shadcn-ui/ui and
wshobson/agents (web/TypeScript/Capacitor), dart-lang/skills and
flutter/agent-plugins (Dart/Flutter), madteacher/mad-agents-skills
(Flutter/Dart and meta skills), the M3 Expressive skills by
asimawdah and sanikantv (Compose), and codeatcode/oss-ai-skills
(no Kotlin section).
