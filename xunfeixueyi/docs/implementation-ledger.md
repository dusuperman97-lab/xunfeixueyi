# Implementation Ledger

## Scope

Change: `add-wechat-student-miniprogram`

Implementation root: `D:/idea_workspace/xun-fei-xue-yi3/xunfeixueyi`

This session implemented the mini program client only. The current client now uses direct Spring Controller endpoints for scheme B; WeChat appid/appsecret ownership, WeChat Developer Tools manual QA, and real-device QA remain outside this directory.

## Decisions

- Technology stack: UniApp + Vue 3 + Pinia, matching the OpenSpec recommendation and existing Vue team experience.
- Bottom navigation: `首页 | 课程 | 路径 | 题库 | 我的`.
- Primary cross-module action: `问 AI`; `继续学习` remains a secondary shortcut.
- Request session: inject existing backend `token` header and clear session on unauthorized responses.
- Data loading: pages call direct-controller API wrappers first, then use local mock fallback for front-end preview when backend modules are unavailable.
- AI transport: stream/chunk path first, final-answer fallback second.
- Digital human: course-context chat first, static avatar/text fallback if mini program avatar playback is unavailable.

## Evidence

- Red test run before implementation failed because production modules were missing.
- Unit tests after implementation: `npm run test:unit` passed 22/22.
- OpenSpec validation: `openspec validate add-wechat-student-miniprogram --strict` passed.
- Dependency resolution: `npm install --package-lock-only --ignore-scripts` passed after pinning UniApp packages to `3.0.0-5010520260709001` and Vite to `5.2.8`.
- Review fixes: added bound-login resume, tab-aware post-login redirect, course/knowledge/type/keyword question filtering, missing workspace learning event types, and duplicate-submit protection with a stable idempotency key.
- Home/course visual pass: `npm run test:unit` passed 25/25 after adding course catalog filtering tests.
- Mini program build pass: `npm run build:mp-weixin` completed and generated `dist/build/mp-weixin/app.json`.
- WeChat DevTools import fix: `project.config.json` now points `miniprogramRoot` to `dist/build/mp-weixin/`, matching UniApp build output instead of the source root.

## Completed Client Areas

- Mini program project structure and UniApp configuration.
- Request wrapper, ResponseVO normalization, safe retry, unauthorized handling.
- Auth session restore, bound/unbound login state, redirect after login.
- Shared DTO-style mock adapters for user, course, workspace, path, questions, assistant, digital human, and profile.
- Student account login pages.
- Home page as the OpenSpec learning dashboard: today learning card, eight first-phase module shortcuts, independent empty states, retry/stale refresh notices, recent courses, path task, wrong-question review, and recommended resources.
- Course list using category tabs, keyword search, cover-rich list cards, empty state, and BFF/mock course normalization.
- Local static PNG assets for course covers.
- Mini program project ignore rules for `node_modules/`, `dist/`, IDE files, private config, logs and caches.
- Learning path mobile route hub.
- Question bank, practice draft storage, wrong-question review.
- AI assistant message UI and transport fallback.
- Digital human list/detail with capability state and text fallback.
- Personal center and settings.
- Exam session recovery from active session/status data, saved answers, deadline and submit endpoints.
- AI assistant history list, message loading, new conversation, rename/delete, cancel, retry, partial answer preservation, and AI explanation event recording.
- Digital human detail short-lived ticket retrieval with sanitized playback fields and text fallback.
- First-login profile guidance using mini program storage plus backend profile status.
- Visual QA and API boundary documentation.

## 2026-07-29 Follow-up Evidence

- Unit tests: `npm run test:unit` passed 38/38.
- WeChat mini program build: `npm run build:mp-weixin` completed and generated `dist/build/mp-weixin`.
- Non-scope homepage terms removed from source: no matches for `太阳/商城/机构介绍/荣誉/师资/体育运动`.
- Removed unused non-scope static assets for teacher carousel and the football course cover.
- OpenSpec task updates marked complete for client-verifiable items: 4.3, 4.5, 7.3, 8.1, 8.4, 9.3, 10.4, 12.3.

## 2026-07-29 Strict Scope Follow-up

- Removed course card enrollment and quota UI (`startTime`, `remainingQuota`, `enrolledCount`) because the OpenSpec course card is a learning-progress card, not an enrollment or operations card.
- Removed the WeChat location permission declaration from `src/manifest.json`; first-phase OpenSpec does not include campus, classroom location, or institution location features.
- Replaced remaining mock/test course titles that used training-program or sports wording with learning-domain examples.
- Removed the empty `src/static/teachers` directory after teacher assets were confirmed outside first-phase scope.
- Strict source/test scan found no remaining non-scope terms or enrollment/location fields: `太阳/商城/机构介绍/荣誉/师资/体育运动/足球/在线咨询/运营广告/培训班/startTime/remainingQuota/enrolledCount/scope.userLocation`.
- Unit tests after strict-scope cleanup: `npm run test:unit` passed 38/38.
- OpenSpec validation after task updates: `openspec validate add-wechat-student-miniprogram --strict` passed.
- WeChat mini program build after strict-scope cleanup: `npm run build:mp-weixin` completed.

## 2026-07-30 Home Module Runtime Fix

- Fixed WeChat DevTools runtime error `module 'utils/homeDashboard.js' is not defined` on `pages/home/index`.
- Root cause: the generated home page JS required `../../utils/homeDashboard.js`; the runtime package reported that external utils module was missing from the WeChat appservice module table.
- Moved the home dashboard helper to `src/pages/home/dashboard.js` and updated the home page to require `./dashboard.js`, keeping the helper in the same page directory as the generated page module.
- Added regression test `tests/homePageRuntimeDependency.test.mjs`; it failed before the import move and now passes.
- Unit tests after the fix: `npm run test:unit` passed 39/39.
- WeChat mini program build after the fix: `npm run build:mp-weixin` completed, generated `dist/build/mp-weixin/pages/home/dashboard.js`, and `pages/home/index.js` no longer contains `../../utils/homeDashboard.js`.

## Remaining Server / QA Work

- The mini program now targets direct controller endpoints instead of `/miniapp/*` BFF routes. Remaining external QA still needs AppID ownership/domain checks and real-device validation.
- Release/domain/privacy checklist is documented in `docs/release-config.md`.
- Remaining external QA: confirm AppID ownership and production domains in the WeChat console, enable the WeChat Developer Tools service port for CLI/manual QA, and run real-device iOS/Android QA.

## 2026-07-30 Backend and Full Verification Evidence

- Backend targeted tests passed for mini program auth, BFF authorization, course progress isolation, question-bank ownership/adapters, learning-event idempotency, assistant/digital-human support, and secret masking.
- Backend full suite passed after adding OSS credential log regression coverage: `mvn test` reported 96 tests, 0 failures, 0 errors, 0 skipped.
- Mini program unit suite passed: `npm run test:unit` reported 42 tests, 0 failures.
- Mini program build passed: `npm run build:mp-weixin`.
- OpenSpec validation passed: `openspec validate add-wechat-student-miniprogram --strict`.
- WeChat DevTools CLI was located, but manual/preview QA is blocked until the IDE service port is enabled; CLI returned `#initialize-error: wait IDE port timeout`.
