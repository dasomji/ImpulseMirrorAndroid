# Trust log

Precedents and actions under trust rules for ImpulseMirrorAndroid, newest last. Format and rules: the kitchen's trust skill (https://github.com/dasomji/chefs-kitchen/blob/main/skills/trust/SKILL.md).

## 2026-12-14 · Merging the Android port's stacked PRs in their thread
- Case: the initial Android port is delivered as a stack of PRs (IMA tickets). Affected: only Daniel (no users yet; the APK is sideloaded by him); a bad merge is noticed on his device or in CI and undone with a revert PR.
- Proposal: none; Daniel gave the permission in the request.
- Decision: Daniel, in the T3 thread that started the port: "Use stacked prs, you are allowed to merge - send me the final apk via pi-telegram. Otherwise you're free to merge, I want to see the final product."
- Scope: merging this repo's IMA port PRs from that thread after green CI; changes that weaken checks, hooks or CI are not covered.
- Rule: none (a standing permission, not a register rule).
- Link: https://github.com/dasomji/ImpulseMirrorAndroid

## 2026-12-14 · Stack merged under the standing permission
- Action: merged PRs #1–#10 (IMA-2 to IMA-11) into `main` with `--merge --match-head-commit`, each with a merge receipt on the PR and CI `check-full` green on its head (#1 was merged before the repo had any Actions run — GitHub only started PR runs once the workflow existed on `main`; its receipt records that limitation).
- Review: Codex (gpt-6.1-sol) reviewed the whole stack; its nine findings were fixed in #10 before merging.
- Incident: deleting `ima-2-scaffold` after merging #1 closed #2 instead of retargeting it; the branch was restored, #2 reopened and retargeted. Later merges retarget the next PR before deleting a branch.

## 2026-12-14 · Feedback round merged under the same permission
- Action: merged PRs #12–#15 (IMA-13 dictation fallback, IMA-14/15 zzz glyph and app icons, IMA-16 Mirror styles setting, IMA-17 intercept shield) with `--merge --match-head-commit`, receipts on each PR, CI `check-full` green on every head.
- Review: Codex (gpt-6.1-sol, high) reviewed the stack; three findings (download-recognizer lifetime, stale speech callbacks, shield lifted by its own window event) were fixed before merging.
- Note: #14 also carried a CI run cancelled by concurrency on the same commit; the merge check now ignores cancelled duplicates and still requires a green run.

## 2026-12-15 · Merging website mirrors (IMA-20) after green CI
- Case: IMA-20 adds an optional second accessibility service and a web-app switch, and reverses the website non-goal. Affected: only Daniel; undone with a revert PR.
- Decision: Daniel, in the T3 thread that asked for the feature, after the hand-off that named the new permission and the untested browsers: "you can merge it once ci is green and then send me the apk via pi-telegram".
- Scope: the IMA-20 PR only.
- Rule: none (a one-off permission).

## 2026-12-15 · Merging website icons and web app mirrors after green CI
- Case: adds the internet permission (checking a website the user adds and fetching its icon), and web app mirrors, for which the Website access service also notices home screen taps when Firefox is installed. The check that forbade `INTERNET` is replaced by `scripts/check_network.py`, which limits network code to `SiteLookup`. Affected: only Daniel; undone with a revert PR.
- Decision: Daniel, in the T3 thread that asked for both, after the hand-off that named the limits: "yes, merge it once ci is green and send me the apk".
- Scope: that one PR only.
- Rule: none (a one-off permission).
