# Trust log

Precedents and actions under trust rules for ImpulseMirrorAndroid, newest last. Format and rules: the kitchen's trust skill (https://github.com/dasomji/chefs-kitchen/blob/main/skills/trust/SKILL.md).

## 2026-12-14 · Merging the Android port's stacked PRs in their thread
- Case: the initial Android port is delivered as a stack of PRs (IMA tickets). Affected: only Daniel (no users yet; the APK is sideloaded by him); a bad merge is noticed on his device or in CI and undone with a revert PR.
- Proposal: none; Daniel gave the permission in the request.
- Decision: Daniel, in the T3 thread that started the port: "Use stacked prs, you are allowed to merge - send me the final apk via pi-telegram. Otherwise you're free to merge, I want to see the final product."
- Scope: merging this repo's IMA port PRs from that thread after green CI; changes that weaken checks, hooks or CI are not covered.
- Rule: none (a standing permission, not a register rule).
- Link: https://github.com/dasomji/ImpulseMirrorAndroid
