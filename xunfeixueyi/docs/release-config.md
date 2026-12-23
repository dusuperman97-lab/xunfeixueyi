# Mini Program Release Configuration

## Engineering Decisions

- Stack: UniApp + Vue 3 + Pinia, built with `npm run build:mp-weixin`.
- Mini program AppID in `src/manifest.json`: `wx0d11ec08f9ec4c07`.
- Runtime environment names: `development`, `test`, `production`.
- Client source marker: `WECHAT_MINIPROGRAM`.
- Release target for this change: WeChat mini program trial/preview build from `dist/build/mp-weixin`, then formal release after WeChat console checks and real-device QA.

## Server-Side WeChat Secrets

The mini program client must not contain WeChat secrets. The backend reads these values from environment or local secret config:

- `WECHAT_MINIAPP_APP_ID`
- `WECHAT_MINIAPP_APP_SECRET`
- `WECHAT_MINIAPP_CODE2_SESSION_URL`
- `WECHAT_MINIAPP_BIND_TICKET_TTL_SECONDS`
- `WECHAT_MINIAPP_MOCK_CODE_EXCHANGE`

Production must keep `WECHAT_MINIAPP_MOCK_CODE_EXCHANGE=false`.

## Domain Checklist

Code-side environment defaults are in `src/config/env.js`.

- Request domain: `baseUrl`
- Upload domain: `uploadUrl`
- Download domain: same host as `baseUrl` unless file download is split by deployment
- Media domain: `mediaUrl`
- Web-view domain: only needed if the digital-human fallback uses a web-view provider page

Before formal release, replace example hosts with owned HTTPS domains and register them in the WeChat console:

- `https://api.example.com`
- `https://media.example.com`
- `https://test-api.example.com`
- `https://test-media.example.com`

## Privacy Text Draft

This mini program uses WeChat login only to identify and bind an existing student account. The server stores the WeChat openid/unionid binding, login audit fields, learning progress, practice records, AI assistant conversation context, digital-human interaction context, and profile learning statistics needed to provide the learning service. The mini program does not store WeChat `session_key`, WeChat `appsecret`, model API keys, avatar provider secrets, or long-lived third-party provider credentials on the client.

## Review Checklist

- AppID ownership is confirmed in the WeChat console by the project owner.
- Request/upload/download/media/web-view domains are registered with HTTPS certificates.
- `urlCheck` remains enabled for production builds.
- Mock fallback is disabled in production unless explicitly approved for testing.
- WeChat login, student binding, tab navigation, course learning, question bank, learning path, AI assistant, digital human fallback, profile, and logout are verified in WeChat Developer Tools.
- iOS and Android real-device QA covers weak network, background resume, media playback, streaming fallback, long answers, and token expiry.
- AI and digital-human entry text is review-safe and has a non-streaming/text fallback.
- No generated `dist/`, `target/`, `uploads/`, logs, secrets, IDE files, or dependency directories are staged for commit.
