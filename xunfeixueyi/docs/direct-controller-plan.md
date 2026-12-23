# Direct Controller Adaptation Plan

## Enhanced Task

Adapt the existing UniApp WeChat student mini program to use the original backend controllers from `D:/idea_workspace/xun-fei-xue-yi4/src/main/java/com/project/platform/controller` instead of the `/miniapp/*` BFF routes.

## Confirmed Scope

- Replace WeChat one-tap login with student username/password login.
- Call `POST /common/login` with `type: "STUDENT"`.
- Continue storing only the backend `token` and a non-sensitive current-user summary.
- Replace `/miniapp/*` API calls with direct controller endpoints where possible.
- Keep the current redesigned page structure and visual direction unless API changes require small copy updates.

## Boundaries

- Do not modify `xun-fei-xue-yi4` backend code in this task.
- Do not commit or stage `dist/**`, `node_modules/**`, logs, local env files, IDE files, or generated build output.
- If a previous `/miniapp/*` aggregation has no single backend equivalent, compose direct endpoints in the frontend API module and normalize the response.
- If a direct backend route requires server-sent events that UniApp request cannot consume as a stream, keep the existing final-answer fallback behavior and return a stable text fallback.

## Endpoint Direction

- Auth: `/common/login`, `/common/currentUser`.
- Course list/workspace: `/course/list`, `/course/selectById/{id}`, `/chapter/listByCourseId/{courseId}`, `/section/selectById/{id}`, `/learning-workspace/section/{sectionId}/overview`, `/section/complete`.
- Learning events: `/learning-workspace/events` and `/learning-assistant/events`.
- Learning path: `/xunfei/learning-path/get`, `/xunfei/learning-path/generate-personal`, `/xunfei/learning-path/delete`.
- Question bank and exam: `/course/questions/{courseId}`, `/api/test-record/*`, `/api/exam-session/*`.
- Assistant: `/xunfei/chat/sessions`, `/xunfei/chat/messages`, `/xunfei/chat/title`, `/xunfei/chat/session`; chat send uses a compatibility fallback unless a non-stream endpoint is available.
- Digital human: `/digitalHuman/list`, `/course/digital-human/avatar-ticket`, `/course/digital-human/chat` compatibility fallback.
- Profile: `/profile/get-student-profile`, `/profile/dashboard`.

## Verification

- `npm run test:unit`
- `npm run build:mp-weixin`

