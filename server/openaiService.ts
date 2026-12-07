import { getDayCurriculum, PERSISTENT_TEACHER_SYSTEM_PROMPT } from "./curriculum.ts";

export class AiServiceError extends Error {
  statusCode: number;
  code: string;
  retryable: boolean;

  constructor(message: string, statusCode: number, code: string, retryable: boolean) {
    super(message);
    this.name = "AiServiceError";
    this.statusCode = statusCode;
    this.code = code;
    this.retryable = retryable;
  }
}

export interface GeneratedQuestion {
  index: number;
  english_prompt: string;
  grammar_point: string;
  context_note: string;
}

export interface GeneratedLesson {
  day_number: number;
  lesson_title: string;
  grammar_objective: string;
  grammar_explanation: string;
  questions: GeneratedQuestion[];
}

export interface MarkingResult {
  correct: boolean;
  score: 0 | 1;
  learner_answer: string;
  corrected_answer: string;
  explanation: string;
  grammar_point: string;
  optional_natural_alternative: string;
  next_question_allowed: boolean;
  error_category:
    | "none"
    | "minor_accent_spelling"
    | "unnatural_phrasing"
    | "grammar_error"
    | "meaning_error"
    | "uncertain";
}

export interface LessonSummaryResult {
  strengths: string[];
  mistakes_summary: string[];
  topics_to_practise: string[];
  overall_feedback: string;
}

export interface GenerateLessonInput {
  dayNumber: number;
  completedHistorySummary: string;
  weakAreas: string[];
  recurringErrors: string[];
  previousQuestionsAsked: string[];
}

export interface MarkAnswerInput {
  dayNumber: number;
  lessonTitle: string;
  lessonObjective: string;
  grammarExplanation: string;
  questionIndex: number;
  englishPrompt: string;
  grammarPoint: string;
  learnerAnswer: string;
  learningHistorySummary: string;
  weakAreas: string[];
  recurringErrors: string[];
}

export interface SummaryInput {
  dayNumber: number;
  lessonTitle: string;
  totalScore: number;
  attempts: Array<{
    questionIndex: number;
    englishPrompt: string;
    learnerAnswer: string;
    correctedAnswer: string;
    correct: boolean;
    grammarPoint: string;
    explanation: string;
  }>;
  weakAreas: string[];
}

const OPENAI_RESPONSES_URL = "https://api.openai.com/v1/responses";
const REQUEST_TIMEOUT_MS = 30_000;

export function getConfiguredModel(): string {
  const configured = process.env.OPENAI_MODEL?.trim();
  return configured && configured.length > 0 ? configured : "gpt-4.1-mini";
}

export function isOpenAiConfigured(): boolean {
  const key = process.env.OPENAI_API_KEY?.trim();
  return Boolean(key && key.length > 0 && key !== "YOUR_OPENAI_API_KEY");
}

function extractResponseText(payload: unknown): string {
  if (!payload || typeof payload !== "object") {
    throw new AiServiceError("Empty response from OpenAI API.", 502, "EMPTY_RESPONSE", true);
  }

  const data = payload as Record<string, unknown>;
  if (typeof data.output_text === "string" && data.output_text.trim().length > 0) {
    return data.output_text;
  }

  if (Array.isArray(data.output)) {
    for (const item of data.output) {
      if (!item || typeof item !== "object") continue;
      const itemObj = item as Record<string, unknown>;
      if (Array.isArray(itemObj.content)) {
        for (const contentItem of itemObj.content) {
          if (!contentItem || typeof contentItem !== "object") continue;
          const part = contentItem as Record<string, unknown>;
          if (part.type === "output_text" && typeof part.text === "string" && part.text.trim().length > 0) {
            return part.text;
          }
          if (part.type === "refusal" && typeof part.refusal === "string") {
            throw new AiServiceError(`AI refused request: ${part.refusal}`, 502, "AI_REFUSAL", false);
          }
        }
      }
    }
  }

  throw new AiServiceError("OpenAI response did not contain structured output text.", 502, "INVALID_AI_OUTPUT", true);
}

async function callOpenAiResponsesApi<T>(params: {
  schemaName: string;
  schema: Record<string, unknown>;
  userPrompt: string;
  instructions?: string;
}): Promise<T> {
  if (!isOpenAiConfigured()) {
    throw new AiServiceError(
      "OPENAI_API_KEY is not configured on the backend server. Set it in your backend environment variables.",
      503,
      "OPENAI_NOT_CONFIGURED",
      false
    );
  }

  const apiKey = process.env.OPENAI_API_KEY!.trim();
  const model = getConfiguredModel();
  const controller = new AbortController();
  const timeoutId = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);

  try {
    const response = await fetch(OPENAI_RESPONSES_URL, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${apiKey}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        model,
        instructions: params.instructions ?? PERSISTENT_TEACHER_SYSTEM_PROMPT,
        input: params.userPrompt,
        temperature: 0.2,
        text: {
          format: {
            type: "json_schema",
            name: params.schemaName,
            strict: true,
            schema: params.schema
          }
        }
      }),
      signal: controller.signal
    });

    if (!response.ok) {
      const errorText = await response.text().catch(() => "");
      let apiMessage = `OpenAI API returned status ${response.status}.`;
      try {
        const parsed = JSON.parse(errorText) as { error?: { message?: string; code?: string } };
        if (parsed?.error?.message) {
          apiMessage = parsed.error.message;
        }
      } catch {
        // Ignore JSON parse errors on error body
      }

      if (response.status === 401 || response.status === 403) {
        throw new AiServiceError(
          `OpenAI authentication failed (${response.status}): check OPENAI_API_KEY on the backend.`,
          502,
          "OPENAI_AUTH_ERROR",
          false
        );
      }
      if (response.status === 429) {
        throw new AiServiceError(
          `OpenAI rate limit or quota exceeded: ${apiMessage}`,
          503,
          "OPENAI_RATE_LIMIT",
          true
        );
      }
      if (response.status >= 500) {
        throw new AiServiceError(
          `OpenAI service temporarily unavailable (${response.status}). Please retry.`,
          503,
          "OPENAI_UPSTREAM_UNAVAILABLE",
          true
        );
      }
      throw new AiServiceError(`OpenAI request rejected (${response.status}): ${apiMessage}`, 502, "OPENAI_BAD_REQUEST", false);
    }

    const rawJson = (await response.json()) as unknown;
    const outputText = extractResponseText(rawJson);

    try {
      return JSON.parse(outputText) as T;
    } catch {
      throw new AiServiceError("Failed to parse JSON from OpenAI response.", 502, "JSON_PARSE_ERROR", true);
    }
  } catch (err) {
    if (err instanceof AiServiceError) {
      throw err;
    }
    if (err instanceof Error && err.name === "AbortError") {
      throw new AiServiceError(
        "The AI marking service timed out after 30 seconds. Your answer was preserved — please retry.",
        504,
        "OPENAI_TIMEOUT",
        true
      );
    }
    throw new AiServiceError(
      "Could not reach the OpenAI service. Your answer was preserved — please retry.",
      503,
      "OPENAI_NETWORK_ERROR",
      true
    );
  } finally {
    clearTimeout(timeoutId);
  }
}

const LESSON_GENERATION_SCHEMA: Record<string, unknown> = {
  type: "object",
  additionalProperties: false,
  required: ["day_number", "lesson_title", "grammar_objective", "grammar_explanation", "questions"],
  properties: {
    day_number: { type: "integer" },
    lesson_title: { type: "string" },
    grammar_objective: { type: "string" },
    grammar_explanation: { type: "string" },
    questions: {
      type: "array",
      minItems: 5,
      maxItems: 5,
      items: {
        type: "object",
        additionalProperties: false,
        required: ["index", "english_prompt", "grammar_point", "context_note"],
        properties: {
          index: { type: "integer" },
          english_prompt: { type: "string" },
          grammar_point: { type: "string" },
          context_note: { type: "string" }
        }
      }
    }
  }
};

const MARKING_RESULT_SCHEMA: Record<string, unknown> = {
  type: "object",
  additionalProperties: false,
  required: [
    "correct",
    "score",
    "learner_answer",
    "corrected_answer",
    "explanation",
    "grammar_point",
    "optional_natural_alternative",
    "next_question_allowed",
    "error_category"
  ],
  properties: {
    correct: { type: "boolean" },
    score: { type: "integer", enum: [0, 1] },
    learner_answer: { type: "string" },
    corrected_answer: { type: "string" },
    explanation: { type: "string" },
    grammar_point: { type: "string" },
    optional_natural_alternative: { type: "string" },
    next_question_allowed: { type: "boolean" },
    error_category: {
      type: "string",
      enum: [
        "none",
        "minor_accent_spelling",
        "unnatural_phrasing",
        "grammar_error",
        "meaning_error",
        "uncertain"
      ]
    }
  }
};

const LESSON_SUMMARY_SCHEMA: Record<string, unknown> = {
  type: "object",
  additionalProperties: false,
  required: ["strengths", "mistakes_summary", "topics_to_practise", "overall_feedback"],
  properties: {
    strengths: {
      type: "array",
      items: { type: "string" }
    },
    mistakes_summary: {
      type: "array",
      items: { type: "string" }
    },
    topics_to_practise: {
      type: "array",
      items: { type: "string" }
    },
    overall_feedback: { type: "string" }
  }
};

function containsForbiddenPluralPronouns(text: string): boolean {
  return /\b(nosotros|nosotras|vosotros|vosotras)\b/i.test(text);
}

export async function generateDailyLesson(input: GenerateLessonInput): Promise<GeneratedLesson> {
  const curriculum = getDayCurriculum(input.dayNumber);
  const recentQuestions = input.previousQuestionsAsked.slice(-40);

  const userPrompt = `Generate Day ${input.dayNumber} of the 30-day Castilian Spanish course.

COURSE TOPIC FOR DAY ${input.dayNumber}:
- Title: ${curriculum.title}
- Phase: ${curriculum.phase}
- Objective: ${curriculum.objective}
- Key focus points: ${curriculum.focusPoints.join(", ")}

LEARNER HISTORY & ADAPTATION DATA:
${input.completedHistorySummary || "Upper A2 learner in Barcelona moving towards B1."}

WEAK AREAS TO REVISIT NATURALLY:
${input.weakAreas.length > 0 ? input.weakAreas.map((w) => `- ${w}`).join("\n") : "- None recorded"}

RECURRING MISTAKES TO TARGET:
${input.recurringErrors.length > 0 ? input.recurringErrors.map((e) => `- ${e}`).join("\n") : "- None recorded"}

PREVIOUSLY ASKED QUESTIONS (DO NOT REPEAT OR PARAPHRASE CLOSELY):
${recentQuestions.length > 0 ? recentQuestions.map((q) => `- ${q}`).join("\n") : "- None"}

STRICT GENERATION REQUIREMENTS:
1. Return EXACTLY 5 questions (indices 1, 2, 3, 4, 5).
2. Each question must be ONE clear English sentence for the learner to translate into everyday Spanish from Spain (Barcelona context: cafés, metro, flat, work, shops, friends, travel).
3. NEVER use "we", "us", "our", "you all", "nosotros", "nosotras", "vosotros", or "vosotras" in ANY explanation or English question! Use ONLY I, you (singular), he, she, and they.
4. In grammar_explanation:
   - Keep it short, practical, and in plain English (3–6 short sentences or bullet lines).
   - Introduce the new structure before testing it.
   - Include explicit Spanish subject pronouns (yo, tú, él, ella, ellos, ellas) when showing verb forms.
   - If discussing past tenses, use ONLY the labels: WAS HAPPENING, HAPPENED, HAD ALREADY HAPPENED.
   - Do NOT include answers to the 5 questions inside grammar_explanation.
5. In each question's context_note, only state the setting (e.g. "Ordering at a terrace in Gràcia" or "Speaking to a colleague (informal tú)"), NEVER reveal Spanish vocabulary hints or answers.
6. Set day_number to ${input.dayNumber}.`;

  const generated = await callOpenAiResponsesApi<GeneratedLesson>({
    schemaName: "daily_spanish_lesson",
    schema: LESSON_GENERATION_SCHEMA,
    userPrompt
  });

  if (!Array.isArray(generated.questions) || generated.questions.length !== 5) {
    throw new AiServiceError(
      "Generated lesson did not contain exactly 5 questions. Please retry.",
      502,
      "INVALID_QUESTION_COUNT",
      true
    );
  }

  // Validate no forbidden nosotros/vosotros slipped in
  const allText = [
    generated.lesson_title,
    generated.grammar_objective,
    generated.grammar_explanation,
    ...generated.questions.map((q) => `${q.english_prompt} ${q.grammar_point} ${q.context_note}`)
  ].join("\n");

  if (containsForbiddenPluralPronouns(allText)) {
    throw new AiServiceError(
      "Generated lesson violated subject rules (included nosotros/vosotros). Please retry.",
      502,
      "PEDAGOGY_RULE_VIOLATION",
      true
    );
  }

  return {
    day_number: input.dayNumber,
    lesson_title: generated.lesson_title.trim(),
    grammar_objective: generated.grammar_objective.trim(),
    grammar_explanation: generated.grammar_explanation.trim(),
    questions: generated.questions.map((q, idx) => ({
      index: idx + 1,
      english_prompt: q.english_prompt.trim(),
      grammar_point: q.grammar_point.trim(),
      context_note: q.context_note.trim()
    }))
  };
}

export async function markLearnerAnswer(input: MarkAnswerInput): Promise<MarkingResult> {
  const userPrompt = `Mark the learner's Spanish translation for Day ${input.dayNumber}, Question ${input.questionIndex} of 5.

LESSON CONTEXT:
- Lesson title: ${input.lessonTitle}
- Lesson objective: ${input.lessonObjective}
- Grammar note shown to learner: ${input.grammarExplanation}

QUESTION TO TRANSLATE:
- English sentence: "${input.englishPrompt}"
- Target grammar point: ${input.grammarPoint}

LEARNER'S SPANISH ANSWER:
"${input.learnerAnswer}"

RELEVANT LEARNING HISTORY:
${input.learningHistorySummary || "Completed Days 1–22; advancing towards B1."}
- Weak areas: ${input.weakAreas.join(", ") || "None noted"}
- Recurring errors: ${input.recurringErrors.join(", ") || "None noted"}

MARKING RULES:
1. Assess the ACTUAL Spanish sentence written by the learner. Do NOT reject valid alternative Spanish translations, valid word order variations, optional omitted subject pronouns when clear, or valid Castilian synonyms.
2. Distinguish clearly between:
   - Fully correct grammar and meaning (correct: true, score: 1, error_category: "none")
   - Minor spelling or accent mistake where the sentence is otherwise grammatically sound and clear (give credit if genuinely minor: correct: true, score: 1, error_category: "minor_accent_spelling", point out the exact accent/spelling fix in corrected_answer and explanation)
   - Understandable but unnatural Spanish in Spain (decide fairly: if grammatically valid and clear, mark correct: true, score: 1, error_category: "unnatural_phrasing" and provide a natural Spain Castilian phrasing in optional_natural_alternative; if broken grammar, mark correct: false, score: 0)
   - Incorrect grammar such as wrong tense, wrong gender agreement (e.g. un mesa -> una mesa), wrong conjugation, wrong por/para (correct: false, score: 0, error_category: "grammar_error")
   - Incorrect meaning or incomplete/off-topic answer (correct: false, score: 0, error_category: "meaning_error")
   - If the answer is ambiguous or you cannot confidently assess it, explicitly say so in explanation, set error_category to "uncertain", and do NOT invent a false correction.
3. Keep learner_answer exactly as submitted: "${input.learnerAnswer}".
4. If the answer is completely right with no corrections needed, set corrected_answer to the learner's answer (or cleanly punctuated version) and optional_natural_alternative to "" if no alternative is needed.
5. Never use nosotros or vosotros in explanations, corrections, or alternatives.
6. Explain in concise, plain English. For past tenses, use WAS HAPPENING / HAPPENED / HAD ALREADY HAPPENED.
7. Set next_question_allowed to true (unless you cannot assess the answer and specifically need the learner to clarify/re-submit, in which case set it to false).`;

  const result = await callOpenAiResponsesApi<MarkingResult>({
    schemaName: "spanish_marking_result",
    schema: MARKING_RESULT_SCHEMA,
    userPrompt
  });

  const normalizedCorrect = Boolean(result.correct);
  return {
    correct: normalizedCorrect,
    score: normalizedCorrect ? 1 : 0,
    learner_answer: input.learnerAnswer,
    corrected_answer: result.corrected_answer.trim(),
    explanation: result.explanation.trim(),
    grammar_point: result.grammar_point.trim() || input.grammarPoint,
    optional_natural_alternative: result.optional_natural_alternative.trim(),
    next_question_allowed: Boolean(result.next_question_allowed),
    error_category: result.error_category
  };
}

export async function generateLessonSummary(input: SummaryInput): Promise<LessonSummaryResult> {
  const attemptsText = input.attempts
    .map(
      (a) =>
        `Q${a.questionIndex}: "${a.englishPrompt}" | Learner: "${a.learnerAnswer}" | Corrected: "${a.correctedAnswer}" | Correct: ${a.correct} | Grammar: ${a.grammarPoint} | Note: ${a.explanation}`
    )
    .join("\n");

  const userPrompt = `Summarise Day ${input.dayNumber} ("${input.lessonTitle}") where the learner scored ${input.totalScore}/5.

THE 5 QUESTIONS AND RESULTS:
${attemptsText}

EXISTING WEAK AREAS:
${input.weakAreas.join(", ") || "None"}

Provide:
- strengths: 1 to 3 concise plain-English bullet strings about what the learner did well today.
- mistakes_summary: 0 to 4 concise plain-English bullet strings summarising specific mistakes made today (empty array if 5/5 with no errors).
- topics_to_practise: 1 to 3 grammar points or phrasing habits to revisit next.
- overall_feedback: 2 straightforward sentences in plain English (no excessive praise, no nosotros/vosotros, no technical jargon).`;

  return callOpenAiResponsesApi<LessonSummaryResult>({
    schemaName: "daily_lesson_summary",
    schema: LESSON_SUMMARY_SCHEMA,
    userPrompt
  });
}
