# API Boundary

## 会话约定

小程序请求沿用现有后端学生端会话模型：

- 登录成功后本地只保存系统 `token` 和非敏感用户摘要。
- 每个受保护请求通过请求头 `token` 发送 JWT。
- 不使用 `Authorization: Bearer`，避免与现有拦截器不兼容。
- 401/403 会清空本地会话，并携带 attempted page 回到登录页。

## 当前直连 Controller

方案 B 已确认：小程序不再依赖 `/miniapp/*` BFF，请求直接适配原 Spring Controller。

- `POST /common/login`，固定 `type: "STUDENT"`，用于学生账号密码登录。
- `GET /common/currentUser`，用于会话恢复和当前学生摘要。
- `GET /course/list`、`GET /course/selectById/{courseId}`、`GET /chapter/listByCourseId/{courseId}`、`GET /section/selectById/{sectionId}`，用于课程列表和课程工作台聚合。
- `GET /learning-workspace/section/{sectionId}/overview`、`POST /learning-workspace/events`、`POST /learning-assistant/events`，用于小节上下文和学习事件。
- `PUT /section/complete?sectionId={id}&isCompleted=true`，用于小节完成状态。
- `GET /xunfei/learning-path/get`、`POST /xunfei/learning-path/generate-personal`，用于学习路径。
- `GET /api/test-record/wrong-questions`、`GET /api/test-record/practice-records`、`POST /api/test-record/save`，用于题库和练习记录。
- `GET /api/exam-session/active`、`GET /api/exam-session/status`、`POST /api/exam-session/start`、`POST /api/exam-session/save-answer`、`POST /api/exam-session/submit`，用于考试恢复、暂存和提交。
- `GET /xunfei/chat/sessions`、`GET /xunfei/chat/messages`、`PUT /xunfei/chat/title`、`DELETE /xunfei/chat/session`，用于 AI 会话管理。
- `GET /digitalHuman/list`、`GET /course/digital-human/avatar-ticket`、`POST /course/digital-human/chat`，用于数字人列表、票据和讲解。
- `GET /profile/get-student-profile`、`GET /profile/dashboard`，用于个人中心和学习画像。

## 不可信客户端参数

小程序页面不得通过客户端传入的 `userId`、`studentId`、`creatorId` 查询学生数据。以下场景必须由后端从 token 派生当前学生：

- 错题、练习历史、考试历史、学习统计
- 学习路径删除或读取
- 课程工作台访问权校验
- 画像和个人中心数据
- AI 会话 `memoryId` 的归属校验
- 学习事件、资源事件、完成小节事件

## 直连复用但需注意

以下接口已被前端直接复用或聚合，返回结构由 `src/api/*` 模块归一化：

- `/common/currentUser`
- `/course/selectById/{id}`
- `/chapter/listByCourseId/{courseId}`
- `/section/listByChapterId/{chapterId}`
- `/learning-workspace/context`
- `/learning-workspace/section/{sectionId}/overview`
- `/xunfei/learning-path/get`
- `/xunfei/learning-path/generate-personal`
- `/xunfei/chat/sessions`
- `/xunfei/chat/messages`
- `/course/digital-human/chat`
- `/course/digital-human/avatar-ticket`
- `/profile/get-student-profile`
- `/profile/dashboard`
