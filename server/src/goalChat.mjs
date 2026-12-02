export const goalCategories = [
  "House",
  "Fitness",
  "Health",
  "Fun",
  "Social",
  "Work",
  "Learning",
  "Finance",
  "Personal",
  "Community",
];

const priorities = new Set(["HIGH", "MEDIUM", "LOW"]);

export class InvalidChatInputError extends Error {}
export class InvalidModelOutputError extends Error {}

export function validateChatRequest(body) {
  if (!body || typeof body !== "object" || Array.isArray(body)) {
    throw new InvalidChatInputError("Request body must be an object.");
  }

  const { messages } = body;
  if (!Array.isArray(messages) || messages.length === 0 || messages.length > 20) {
    throw new InvalidChatInputError("Send between 1 and 20 chat messages.");
  }

  let previousRole = null;
  for (const message of messages) {
    if (!message || typeof message !== "object" || Array.isArray(message)) {
      throw new InvalidChatInputError("Each message must be an object.");
    }
    if (!["user", "assistant"].includes(message.role) || message.role === previousRole) {
      throw new InvalidChatInputError("Messages must alternate between user and assistant.");
    }
    if (
      typeof message.content !== "string" ||
      message.content.trim().length === 0 ||
      message.content.length > 4000
    ) {
      throw new InvalidChatInputError("Each message must contain 1 to 4000 characters.");
    }
    previousRole = message.role;
  }

  if (messages[messages.length - 1].role !== "user") {
    throw new InvalidChatInputError("The last message must be from the user.");
  }

  return messages.map(({ role, content }) => ({ role, content: content.trim() }));
}

export function parseModelResponse(content) {
  let result;
  try {
    result = JSON.parse(content);
  } catch {
    throw new InvalidModelOutputError("Model response was not valid JSON.");
  }

  if (
    !result ||
    typeof result !== "object" ||
    typeof result.reply !== "string" ||
    result.reply.trim().length === 0 ||
    result.reply.length > 2000
  ) {
    throw new InvalidModelOutputError("Model response did not contain a valid reply.");
  }

  if (result.goalDraft === null) {
    return { reply: result.reply.trim(), goalDraft: null };
  }

  const draft = result.goalDraft;
  if (
    !draft ||
    typeof draft !== "object" ||
    typeof draft.name !== "string" ||
    draft.name.trim().length === 0 ||
    draft.name.length > 120 ||
    typeof draft.description !== "string" ||
    draft.description.length > 1000 ||
    !priorities.has(draft.priority) ||
    !goalCategories.includes(draft.category) ||
    !isValidDate(draft.targetDate) ||
    !Array.isArray(draft.steps) ||
    draft.steps.length > 20 ||
    draft.steps.some(
      (step) => typeof step !== "string" || step.trim().length === 0 || step.length > 200,
    )
  ) {
    throw new InvalidModelOutputError("Model response did not contain a valid goal draft.");
  }

  return {
    reply: result.reply.trim(),
    goalDraft: {
      name: draft.name.trim(),
      description: draft.description.trim(),
      priority: draft.priority,
      targetDate: draft.targetDate,
      category: draft.category,
      steps: draft.steps.map((step) => step.trim()),
    },
  };
}

function isValidDate(value) {
  if (typeof value !== "string" || !/^\d{4}-\d{2}-\d{2}$/.test(value)) {
    return false;
  }
  const [year, month, day] = value.split("-").map(Number);
  const date = new Date(Date.UTC(year, month - 1, day));
  return (
    date.getUTCFullYear() === year &&
    date.getUTCMonth() === month - 1 &&
    date.getUTCDate() === day
  );
}
