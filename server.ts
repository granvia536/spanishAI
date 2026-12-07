import "dotenv/config";
import crypto from "crypto";
import express from "express";
import type { NextFunction, Request, Response } from "express";
import fs from "fs";
import path from "path";
import { COURSE_CURRICULUM, getDayCurriculum } from "./server/curriculum.ts";
import {
  AiServiceError,
  generateDailyLesson,
  generateLessonSummary,
  getConfiguredModel,
  isOpenAiConfigured,
  markLearnerAnswer
} from "./server/openaiService.ts";

const PORT = Number(process.env.PORT || 3000);
const isProduction = process.env.NODE_ENV === "production";

function timingSafeMatch(provided: string, expected: string): boolean {
  const a = Buffer.from(provided, "utf8");
  const b = Buffer.from(expected, "utf8");
  if (a.length !== b.length) return false;
  return crypto.timingSafeEqual(a, b);
}

function optionalBackendAuth(req: Request, res: Response, next: NextFunction): void {
  const configuredToken = process.env.BACKEND_AUTH_TOKEN?.trim();
  if (!configuredToken) {
    next();
    return;
  }
  const authHeader = req.header("authorization") || "";
  const token = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
  if (!token || !timingSafeMatch(token, configuredToken)) {
    res.status(401).json({
      error: "Unauthorized: invalid or missing backend bearer token.",
      code: "BACKEND_UNAUTHORIZED",
      retryable: false
    });
    return;
  }
  next();
}

function asStringArray(value: unknown, maxItems = 40): string[] {
  if (!Array.isArray(value)) return [];
  return value
    .filter((item): item is string => typeof item === "string")
    .map((item) => item.trim())
    .filter((item) => item.length > 0)
    .slice(0, maxItems);
}

function handleRouteError(err: unknown, res: Response): void {
  if (err instanceof AiServiceError) {
    res.status(err.statusCode).json({
      error: err.message,
      code: err.code,
      retryable: err.retryable
    });
    return;
  }
  const message = err instanceof Error ? err.message : "Unexpected backend error.";
  res.status(500).json({
    error: message,
    code: "INTERNAL_ERROR",
    retryable: true
  });
}

async function startServer(): Promise<void> {
  const app = express();
  app.use(express.json({ limit: "256kb" }));

  app.get("/api/health", (_req: Request, res: Response) => {
    res.json({
      ok: true,
      service: "castellano-diario-backend",
      aiConfigured: isOpenAiConfigured(),
      model: getConfiguredModel(),
      authRequired: Boolean(process.env.BACKEND_AUTH_TOKEN?.trim()),
      timestamp: new Date().toISOString()
    });
  });

  app.get("/api/curriculum", (_req: Request, res: Response) => {
    res.json({ days: COURSE_CURRICULUM });
  });

  app.post("/api/lesson/generate", optionalBackendAuth, async (req: Request, res: Response) => {
    try {
      const body = (req.body ?? {}) as Record<string, unknown>;
      const dayNumber = Number(body.dayNumber);
      if (!Number.isInteger(dayNumber) || dayNumber < 1 || dayNumber > 30) {
        res.status(400).json({
          error: "dayNumber must be an integer between 1 and 30.",
          code: "INVALID_DAY_NUMBER",
          retryable: false
        });
        return;
      }

      const completedHistorySummary =
        typeof body.completedHistorySummary === "string" ? body.completedHistorySummary.slice(0, 4000) : "";
      const weakAreas = asStringArray(body.weakAreas, 20);
      const recurringErrors = asStringArray(body.recurringErrors, 30);
      const previousQuestionsAsked = asStringArray(body.previousQuestionsAsked, 100);

      const lesson = await generateDailyLesson({
        dayNumber,
        completedHistorySummary,
        weakAreas,
        recurringErrors,
        previousQuestionsAsked
      });

      res.json(lesson);
    } catch (err) {
      handleRouteError(err, res);
    }
  });

  app.post("/api/lesson/mark", optionalBackendAuth, async (req: Request, res: Response) => {
    try {
      const body = (req.body ?? {}) as Record<string, unknown>;
      const dayNumber = Number(body.dayNumber);
      const questionIndex = Number(body.questionIndex);
      const englishPrompt = typeof body.englishPrompt === "string" ? body.englishPrompt.trim() : "";
      const learnerAnswer = typeof body.learnerAnswer === "string" ? body.learnerAnswer.trim() : "";

      if (!Number.isInteger(dayNumber) || dayNumber < 1 || dayNumber > 30) {
        res.status(400).json({
          error: "dayNumber must be an integer between 1 and 30.",
          code: "INVALID_DAY_NUMBER",
          retryable: false
        });
        return;
      }

      if (!Number.isInteger(questionIndex) || questionIndex < 1 || questionIndex > 5) {
        res.status(400).json({
          error: "questionIndex must be an integer between 1 and 5.",
          code: "INVALID_QUESTION_INDEX",
          retryable: false
        });
        return;
      }

      if (!englishPrompt) {
        res.status(400).json({
          error: "englishPrompt is required.",
          code: "MISSING_PROMPT",
          retryable: false
        });
        return;
      }

      if (!learnerAnswer || learnerAnswer.length > 500) {
        res.status(400).json({
          error: "Please enter a Spanish answer (up to 500 characters).",
          code: "INVALID_ANSWER",
          retryable: false
        });
        return;
      }

      const curriculum = getDayCurriculum(dayNumber);
      const result = await markLearnerAnswer({
        dayNumber,
        lessonTitle:
          typeof body.lessonTitle === "string" && body.lessonTitle.trim()
            ? body.lessonTitle.trim()
            : curriculum.title,
        lessonObjective:
          typeof body.lessonObjective === "string" && body.lessonObjective.trim()
            ? body.lessonObjective.trim()
            : curriculum.objective,
        grammarExplanation:
          typeof body.grammarExplanation === "string" ? body.grammarExplanation.slice(0, 2000) : "",
        questionIndex,
        englishPrompt,
        grammarPoint: typeof body.grammarPoint === "string" ? body.grammarPoint.trim() : curriculum.title,
        learnerAnswer,
        learningHistorySummary:
          typeof body.learningHistorySummary === "string" ? body.learningHistorySummary.slice(0, 4000) : "",
        weakAreas: asStringArray(body.weakAreas, 20),
        recurringErrors: asStringArray(body.recurringErrors, 30)
      });

      res.json(result);
    } catch (err) {
      handleRouteError(err, res);
    }
  });

  app.post("/api/lesson/summary", optionalBackendAuth, async (req: Request, res: Response) => {
    try {
      const body = (req.body ?? {}) as Record<string, unknown>;
      const dayNumber = Number(body.dayNumber);
      const totalScore = Number(body.totalScore);
      const rawAttempts = Array.isArray(body.attempts) ? body.attempts : [];

      if (!Number.isInteger(dayNumber) || dayNumber < 1 || dayNumber > 30) {
        res.status(400).json({
          error: "dayNumber must be an integer between 1 and 30.",
          code: "INVALID_DAY_NUMBER",
          retryable: false
        });
        return;
      }

      if (rawAttempts.length !== 5) {
        res.status(400).json({
          error: "Exactly 5 completed question attempts are required for a daily summary.",
          code: "INVALID_ATTEMPT_COUNT",
          retryable: false
        });
        return;
      }

      const attempts = rawAttempts.map((item, idx) => {
        const obj = (item ?? {}) as Record<string, unknown>;
        return {
          questionIndex: Number(obj.questionIndex) || idx + 1,
          englishPrompt: typeof obj.englishPrompt === "string" ? obj.englishPrompt : "",
          learnerAnswer: typeof obj.learnerAnswer === "string" ? obj.learnerAnswer : "",
          correctedAnswer: typeof obj.correctedAnswer === "string" ? obj.correctedAnswer : "",
          correct: Boolean(obj.correct),
          grammarPoint: typeof obj.grammarPoint === "string" ? obj.grammarPoint : "",
          explanation: typeof obj.explanation === "string" ? obj.explanation : ""
        };
      });

      const curriculum = getDayCurriculum(dayNumber);
      const summary = await generateLessonSummary({
        dayNumber,
        lessonTitle:
          typeof body.lessonTitle === "string" && body.lessonTitle.trim()
            ? body.lessonTitle.trim()
            : curriculum.title,
        totalScore: Number.isFinite(totalScore) ? totalScore : attempts.filter((a) => a.correct).length,
        attempts,
        weakAreas: asStringArray(body.weakAreas, 20)
      });

      res.json(summary);
    } catch (err) {
      handleRouteError(err, res);
    }
  });

  // Frontend serving (Vite dev middleware in dev, static dist in prod)
  if (!isProduction) {
    const { createServer: createViteServer } = await import("vite");
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: "spa"
    });
    app.use(vite.middlewares);
  } else {
    const distDir = path.resolve(process.cwd(), "dist");
    app.use(express.static(distDir));
    app.get("/{*splat}", (_req: Request, res: Response) => {
      const indexFile = path.join(distDir, "index.html");
      if (fs.existsSync(indexFile)) {
        res.sendFile(indexFile);
      } else {
        res.status(404).send("Build output not found. Run npm run build first.");
      }
    });
  }

  app.listen(PORT, "0.0.0.0", () => {
    console.log(`Castellano Diario server listening on http://0.0.0.0:${PORT}`);
  });
}

startServer().catch((err) => {
  console.error("Failed to start server:", err);
  process.exit(1);
});
