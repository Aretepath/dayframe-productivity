import { createServer } from "node:http";
import { timingSafeEqual } from "node:crypto";
import {
  InvalidChatInputError,
  InvalidModelOutputError,
  parseModelResponse,
  validateChatRequest,
} from "./goalChat.mjs";

const port = Number(process.env.PORT ?? 8787);
const accessToken = process.env.APP_ACCESS_TOKEN;
const llmApiKey = process.env.LLM_API_KEY;
const llmBaseUrl = (process.env.LLM_BASE_URL ?? "https://api.openai.com/v1").replace(/\/+$/, "");
const llmModel = process.env.LLM_MODEL ?? "gpt-4o-mini";
const maxBodyBytes = 24 * 1024;

if (!Number.isInteger(port) || port < 1 || port > 65535) {
  throw new Error("PORT must be a valid TCP port.");
}
if (!accessToken || accessToken.length < 24) {
  throw new Error("Set APP_ACCESS_TOKEN to a random token of at least 24 characters.");
}
if (!llmApiKey) {
  throw new Error("Set LLM_API_KEY in the server environment.");
}

const server = createServer(async (request, response) => {
  if (request.method === "GET" && request.url === "/health") {
    return sendJson(response, 200, { ok: true });
  }
  if (request.method !== "POST" || request.url !== "/api/chat") {
    return sendJson(response, 404, { error: "Not found." });
  }
  if (!isAuthorized(request.headers.authorization, accessToken)) {
    return sendJson(response, 401, { error: "Invalid backend access token." });
  }

  try {
    const body = await readJsonBody(request);
    const messages = validateChatRequest(body);
    const result = await requestGoalDraft(messages);
    return sendJson(response, 200, result);
  } catch (error) {
    if (error instanceof InvalidChatInputError) {
      return sendJson(response, 400, { error: error.message });
    }
    if (error instanceof InvalidModelOutputError) {
      console.error("The model returned an invalid goal-chat response.");
      return sendJson(response, 502, { error: "The AI returned an invalid response. Please try again." });
    }
    if (error instanceof RequestBodyError) {
      return sendJson(response, error.status, { error: error.message });
    }
    console.error("Goal chat request failed:", error.message);
    return sendJson(response, 502, { error: "The AI service could not complete the request." });
  }
});

server.listen(port, "0.0.0.0", () => {
  console.log(`Dayframe AI backend listening on port ${port}.`);
});

async function requestGoalDraft(messages) {
  const systemPrompt = [
    "You are a practical productivity coach helping create exactly one draft goal for a personal planning app.",
    "Use the conversation to understand the user's intent. Ask concise clarifying questions instead of inventing missing details.",
    "A draft requires a clear goal name and a specific target date. If either is unclear or missing, return goalDraft as null and ask for the missing information in reply.",
    "When enough information is available, return a concise confirmation in reply and a complete goalDraft. Do not claim it was saved; the app asks the user to confirm.",
    "Use only these priorities: HIGH, MEDIUM, LOW.",
    "Use only these categories: House, Fitness, Health, Fun, Social, Work, Learning, Finance, Personal, Community.",
    `Today's date is ${new Date().toISOString().slice(0, 10)}. Express targetDate as a real calendar date in YYYY-MM-DD format.`,
    "Keep steps actionable and concise. Return at most 8 useful steps, or an empty list if steps are not appropriate.",
    'Return only a JSON object with exactly this shape: {"reply":"text","goalDraft":null} or {"reply":"text","goalDraft":{"name":"text","description":"text","priority":"MEDIUM","targetDate":"YYYY-MM-DD","category":"Personal","steps":["text"]}}.',
  ].join("\n");

  const modelResponse = await fetch(`${llmBaseUrl}/chat/completions`, {
    method: "POST",
    headers: {
      authorization: `Bearer ${llmApiKey}`,
      "content-type": "application/json",
    },
    body: JSON.stringify({
      model: llmModel,
      response_format: { type: "json_object" },
      messages: [{ role: "system", content: systemPrompt }, ...messages],
      max_tokens: 1200,
    }),
    signal: AbortSignal.timeout(60_000),
  });

  if (!modelResponse.ok) {
    console.error(`LLM provider returned HTTP ${modelResponse.status}.`);
    throw new Error("LLM provider request failed.");
  }

  const payload = await modelResponse.json();
  const content = payload?.choices?.[0]?.message?.content;
  if (typeof content !== "string") {
    throw new InvalidModelOutputError("Model response was missing text.");
  }
  return parseModelResponse(content);
}

function isAuthorized(header, expectedToken) {
  if (typeof header !== "string" || !header.startsWith("Bearer ")) {
    return false;
  }
  const provided = Buffer.from(header.slice(7));
  const expected = Buffer.from(expectedToken);
  return provided.length === expected.length && timingSafeEqual(provided, expected);
}

async function readJsonBody(request) {
  const contentLength = Number(request.headers["content-length"] ?? 0);
  if (contentLength > maxBodyBytes) {
    throw new RequestBodyError(413, "Request body is too large.");
  }

  const chunks = [];
  let size = 0;
  for await (const chunk of request) {
    size += chunk.length;
    if (size > maxBodyBytes) {
      throw new RequestBodyError(413, "Request body is too large.");
    }
    chunks.push(chunk);
  }

  try {
    return JSON.parse(Buffer.concat(chunks).toString("utf8"));
  } catch {
    throw new RequestBodyError(400, "Request body must be valid JSON.");
  }
}

function sendJson(response, status, body) {
  response.writeHead(status, {
    "content-type": "application/json; charset=utf-8",
    "cache-control": "no-store",
  });
  response.end(JSON.stringify(body));
}

class RequestBodyError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}
