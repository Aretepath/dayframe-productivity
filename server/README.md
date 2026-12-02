# Dayframe AI backend

This small Node.js service sends chat messages to an OpenAI-compatible chat-completions API and returns a validated goal draft. The Android app only receives the generated draft; it does not save it until the user taps **Add Goal**.

## Requirements

- Node.js 20.6 or later
- An API key for an OpenAI-compatible model provider
- A random backend access token of at least 24 characters

## Run locally

Copy `.env.example` to `.env`, then set `APP_ACCESS_TOKEN` and `LLM_API_KEY`. Keep `.env` private; it is ignored by Git. Set `LLM_BASE_URL` and `LLM_MODEL` to match your provider if needed.

In PowerShell:

```powershell
$env:APP_ACCESS_TOKEN = "use-a-long-random-token-here"
$env:LLM_API_KEY = "your-provider-key"
$env:LLM_BASE_URL = "https://api.openai.com/v1"
$env:LLM_MODEL = "gpt-4o-mini"
node .\src\server.mjs
```

Alternatively, after filling out `.env`, run `npm start`.

The health endpoint is `http://localhost:8787/health`. The chat endpoint is `POST /api/chat` with a bearer token and JSON body:

```json
{
  "messages": [
    { "role": "user", "content": "Help me plan a fitness goal for the end of June." }
  ]
}
```

The response contains `reply` and an optional `goalDraft`. A draft includes a name, description, priority, ISO target date, category, and steps. The app validates it and asks for confirmation before adding it to the active plan.

For the Android emulator, the app's initial backend URL is `http://10.0.2.2:8787`. Set the same `APP_ACCESS_TOKEN` in the app's AI Coach connection settings. For a physical device or production, use a reachable HTTPS endpoint. Do not expose a development server directly to the internet; use TLS, a strong access token, and suitable hosting protections.

Run backend tests with `npm test`.
