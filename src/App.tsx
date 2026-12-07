import { useEffect, useMemo, useState } from "react";
import { BookOpen, BarChart3, Settings, CheckCircle2, AlertCircle, RotateCcw, Download } from "lucide-react";
import {
  createInitialSeedState,
  type LessonDayRecord,
  type QuestionAttempt,
  type StoredProgressState
} from "./data/seedProgress.ts";

const STORAGE_KEY = "castellano_diario_progress_v1";

type Tab = "home" | "lesson" | "results" | "progress" | "settings";

interface HealthStatus {
  ok: boolean;
  aiConfigured: boolean;
  model: string;
  authRequired: boolean;
}

interface MarkingResponse {
  correct: boolean;
  score: 0 | 1;
  learner_answer: string;
  corrected_answer: string;
  explanation: string;
  grammar_point: string;
  optional_natural_alternative: string;
  next_question_allowed: boolean;
  error_category: string;
}

function loadProgress(): StoredProgressState {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw) {
      return JSON.parse(raw) as StoredProgressState;
    }
  } catch {
    // Ignore storage errors and return seed
  }
  return createInitialSeedState(false);
}

export default function App() {
  const [state, setState] = useState<StoredProgressState>(() => loadProgress());
  const [tab, setTab] = useState<Tab>("home");
  const [selectedResultsDay, setSelectedResultsDay] = useState<number>(22);
  const [health, setHealth] = useState<HealthStatus | null>(null);
  const [healthError, setHealthError] = useState<string | null>(null);
  const [checkingHealth, setCheckingHealth] = useState(false);

  // Active lesson flow state
  const [lessonDayNumber, setLessonDayNumber] = useState<number>(state.activeDayNumber);
  const [currentQuestionIndex, setCurrentQuestionIndex] = useState<number>(1);
  const [answerInput, setAnswerInput] = useState<string>("");
  const [loadingLesson, setLoadingLesson] = useState(false);
  const [lessonError, setLessonError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [finalizing, setFinalizing] = useState(false);
  const [bearerToken, setBearerToken] = useState<string>("");
  const [showGrammarNote, setShowGrammarNote] = useState<boolean>(true);
  const [confirmResetOpen, setConfirmResetOpen] = useState<boolean>(false);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // Ignore storage quota errors
    }
  }, [state]);

  const checkHealth = async () => {
    setCheckingHealth(true);
    setHealthError(null);
    try {
      const res = await fetch("/api/health");
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const data = (await res.json()) as HealthStatus;
      setHealth(data);
    } catch (err) {
      setHealth(null);
      setHealthError(err instanceof Error ? err.message : "Could not reach backend.");
    } finally {
      setCheckingHealth(false);
    }
  };

  useEffect(() => {
    void checkHealth();
  }, []);

  const activeDay = useMemo(
    () => state.days.find((d) => d.dayNumber === state.activeDayNumber) ?? state.days[22],
    [state.days, state.activeDayNumber]
  );

  const completedCount = useMemo(
    () => state.days.filter((d) => d.status === "COMPLETED").length,
    [state.days]
  );

  const lastScoredDay = useMemo(
    () => [...state.days].reverse().find((d) => d.status === "COMPLETED" && d.scoreVerified && d.score !== null),
    [state.days]
  );

  const verifiedAverage = useMemo(() => {
    const scored = state.days.filter((d) => d.scoreVerified && d.score !== null).map((d) => d.score as number);
    if (scored.length === 0) return null;
    return (scored.reduce((a, b) => a + b, 0) / scored.length).toFixed(1);
  }, [state.days]);

  const currentLessonDay = useMemo(
    () => state.days.find((d) => d.dayNumber === lessonDayNumber),
    [state.days, lessonDayNumber]
  );

  const currentAttempt = useMemo(
    () => currentLessonDay?.attempts.find((a) => a.questionIndex === currentQuestionIndex),
    [currentLessonDay, currentQuestionIndex]
  );

  const allMistakes = useMemo(() => {
    const list: Array<{ dayNumber: number; attempt: QuestionAttempt }> = [];
    for (const d of state.days) {
      for (const a of d.attempts) {
        if (a.isCorrect === false) {
          list.push({ dayNumber: d.dayNumber, attempt: a });
        }
      }
    }
    return list.reverse();
  }, [state.days]);

  const authHeaders = (): Record<string, string> => {
    const headers: Record<string, string> = { "Content-Type": "application/json" };
    if (bearerToken.trim()) {
      headers.Authorization = `Bearer ${bearerToken.trim()}`;
    }
    return headers;
  };

  const buildHistorySummaryText = (): string => {
    const completedLines = state.days
      .filter((d) => d.status === "COMPLETED" || d.status === "PARTIAL_HISTORICAL")
      .map((d) => {
        if (d.status === "PARTIAL_HISTORICAL") {
          return `Day ${d.dayNumber} (${d.title}): partial (${d.answeredCount}/5 answered)`;
        }
        return d.scoreVerified && d.score !== null
          ? `Day ${d.dayNumber} (${d.title}): ${d.score}/5`
          : `Day ${d.dayNumber} (${d.title}): completed (unverified score)`;
      });
    return completedLines.join("\n");
  };

  const startOrResumeLesson = async (dayNumber: number) => {
    setLessonDayNumber(dayNumber);
    setTab("lesson");
    setLessonError(null);
    setSubmitError(null);

    const existing = state.days.find((d) => d.dayNumber === dayNumber);
    if (existing && existing.attempts.length === 5 && existing.status !== "NOT_STARTED") {
      const firstUnanswered =
        existing.attempts.find((a) => a.learnerAnswer === null)?.questionIndex ?? 5;
      setCurrentQuestionIndex(firstUnanswered);
      const existingAtt = existing.attempts.find((a) => a.questionIndex === firstUnanswered);
      if (existingAtt?.learnerAnswer) {
        setAnswerInput(existingAtt.learnerAnswer);
      } else if (state.draft.dayNumber === dayNumber && state.draft.questionIndex === firstUnanswered) {
        setAnswerInput(state.draft.text);
      } else {
        setAnswerInput("");
      }
      return;
    }

    setLoadingLesson(true);
    try {
      const previousQuestionsAsked = state.days.flatMap((d) =>
        d.attempts.map((a) => a.englishPrompt)
      );
      const recurringErrors = allMistakes.slice(0, 10).map(
        (m) =>
          `Day ${m.dayNumber}: '${m.attempt.learnerAnswer}' -> '${m.attempt.correctedAnswer}' (${m.attempt.grammarPoint})`
      );

      const res = await fetch("/api/lesson/generate", {
        method: "POST",
        headers: authHeaders(),
        body: JSON.stringify({
          dayNumber,
          completedHistorySummary: buildHistorySummaryText(),
          weakAreas: state.weakAreas.map((w) => `${w.topic}: ${w.note}`),
          recurringErrors,
          previousQuestionsAsked
        })
      });

      const payload = await res.json();
      if (!res.ok) {
        throw new Error(payload.error || "Could not generate daily lesson.");
      }

      const attempts: QuestionAttempt[] = (payload.questions as Array<{
        index: number;
        english_prompt: string;
        grammar_point: string;
        context_note: string;
      }>).map((q) => ({
        questionIndex: q.index,
        englishPrompt: q.english_prompt,
        grammarPoint: q.grammar_point,
        contextNote: q.context_note,
        learnerAnswer: null,
        correctedAnswer: null,
        explanation: null,
        optionalNaturalAlternative: null,
        isCorrect: null,
        score: null,
        errorCategory: null
      }));

      setState((prev) => ({
        ...prev,
        activeDayNumber: dayNumber,
        days: prev.days.map((d) =>
          d.dayNumber === dayNumber
            ? {
                ...d,
                title: payload.lesson_title,
                objective: payload.grammar_objective,
                grammarExplanation: payload.grammar_explanation,
                status: "IN_PROGRESS",
                answeredCount: 0,
                attempts
              }
            : d
        )
      }));
      setCurrentQuestionIndex(1);
      setAnswerInput("");
    } catch (err) {
      setLessonError(err instanceof Error ? err.message : "Failed to load lesson.");
    } finally {
      setLoadingLesson(false);
    }
  };

  const handleSubmitAnswer = async () => {
    if (!currentLessonDay || !currentAttempt) return;
    const trimmed = answerInput.trim();
    if (!trimmed) {
      setSubmitError("Please write your Spanish translation first.");
      return;
    }

    // Preserve draft before calling backend
    setState((prev) => ({
      ...prev,
      draft: { dayNumber: lessonDayNumber, questionIndex: currentQuestionIndex, text: trimmed }
    }));

    setSubmitting(true);
    setSubmitError(null);
    try {
      const res = await fetch("/api/lesson/mark", {
        method: "POST",
        headers: authHeaders(),
        body: JSON.stringify({
          dayNumber: lessonDayNumber,
          lessonTitle: currentLessonDay.title,
          lessonObjective: currentLessonDay.objective,
          grammarExplanation: currentLessonDay.grammarExplanation,
          questionIndex: currentQuestionIndex,
          englishPrompt: currentAttempt.englishPrompt,
          grammarPoint: currentAttempt.grammarPoint,
          learnerAnswer: trimmed,
          learningHistorySummary: buildHistorySummaryText(),
          weakAreas: state.weakAreas.map((w) => w.topic),
          recurringErrors: allMistakes.slice(0, 8).map(
            (m) => `${m.attempt.grammarPoint}: '${m.attempt.learnerAnswer}' -> '${m.attempt.correctedAnswer}'`
          )
        })
      });

      const payload = await res.json();
      if (!res.ok) {
        throw new Error(payload.error || "Marking failed. Your answer is preserved.");
      }

      const marking = payload as MarkingResponse;
      setState((prev) => {
        const updatedDays = prev.days.map((d) => {
          if (d.dayNumber !== lessonDayNumber) return d;
          const updatedAttempts = d.attempts.map((a) =>
            a.questionIndex === currentQuestionIndex
              ? {
                  ...a,
                  learnerAnswer: marking.learner_answer,
                  correctedAnswer: marking.corrected_answer,
                  explanation: marking.explanation,
                  optionalNaturalAlternative: marking.optional_natural_alternative,
                  isCorrect: marking.correct,
                  score: marking.score,
                  errorCategory: marking.error_category
                }
              : a
          );
          return {
            ...d,
            status: "IN_PROGRESS" as const,
            answeredCount: updatedAttempts.filter((a) => a.learnerAnswer !== null).length,
            attempts: updatedAttempts
          };
        });

        let updatedWeak = [...prev.weakAreas];
        if (!marking.correct || marking.error_category === "minor_accent_spelling" || marking.error_category === "unnatural_phrasing") {
          const topic = marking.grammar_point || currentAttempt.grammarPoint;
          const idx = updatedWeak.findIndex((w) => w.topic.toLowerCase() === topic.toLowerCase());
          const note = marking.corrected_answer
            ? `Day ${lessonDayNumber}: '${marking.learner_answer}' -> '${marking.corrected_answer}'`
            : marking.explanation.slice(0, 120);
          if (idx >= 0) {
            updatedWeak[idx] = {
              ...updatedWeak[idx],
              note,
              occurrenceCount: updatedWeak[idx].occurrenceCount + 1
            };
          } else {
            updatedWeak.unshift({ topic, note, occurrenceCount: 1 });
          }
        }

        return {
          ...prev,
          days: updatedDays,
          weakAreas: updatedWeak,
          draft: marking.next_question_allowed
            ? { dayNumber: 0, questionIndex: 0, text: "" }
            : prev.draft
        };
      });
    } catch (err) {
      setSubmitError(
        err instanceof Error ? err.message : "Connection failed. Your answer is preserved — tap Retry."
      );
    } finally {
      setSubmitting(false);
    }
  };

  const handleNextOrFinish = async () => {
    if (!currentLessonDay) return;
    if (currentQuestionIndex < 5) {
      const nextIdx = currentQuestionIndex + 1;
      setCurrentQuestionIndex(nextIdx);
      const nextAttempt = currentLessonDay.attempts.find((a) => a.questionIndex === nextIdx);
      setAnswerInput(nextAttempt?.learnerAnswer ?? "");
      setSubmitError(null);
      return;
    }

    setFinalizing(true);
    try {
      const totalScore = currentLessonDay.attempts.reduce((sum, a) => sum + (a.score ?? 0), 0);
      let strengths = currentLessonDay.attempts
        .filter((a) => a.isCorrect)
        .map((a) => `Q${a.questionIndex}: ${a.grammarPoint}`);
      let mistakesSummary = currentLessonDay.attempts
        .filter((a) => a.isCorrect === false)
        .map((a) => `Q${a.questionIndex}: '${a.learnerAnswer}' -> '${a.correctedAnswer}'`);
      let topicsToPractise = Array.from(
        new Set(currentLessonDay.attempts.filter((a) => a.isCorrect === false).map((a) => a.grammarPoint))
      );
      let overallFeedback = `Completed Day ${lessonDayNumber} with a score of ${totalScore}/5.`;

      try {
        const res = await fetch("/api/lesson/summary", {
          method: "POST",
          headers: authHeaders(),
          body: JSON.stringify({
            dayNumber: lessonDayNumber,
            lessonTitle: currentLessonDay.title,
            totalScore,
            attempts: currentLessonDay.attempts.map((a) => ({
              questionIndex: a.questionIndex,
              englishPrompt: a.englishPrompt,
              learnerAnswer: a.learnerAnswer ?? "",
              correctedAnswer: a.correctedAnswer ?? "",
              correct: Boolean(a.isCorrect),
              grammarPoint: a.grammarPoint,
              explanation: a.explanation ?? ""
            })),
            weakAreas: state.weakAreas.map((w) => w.topic)
          })
        });
        if (res.ok) {
          const summary = (await res.json()) as {
            strengths: string[];
            mistakes_summary: string[];
            topics_to_practise: string[];
            overall_feedback: string;
          };
          strengths = summary.strengths;
          mistakesSummary = summary.mistakes_summary;
          topicsToPractise = summary.topics_to_practise;
          overallFeedback = summary.overall_feedback;
        }
      } catch {
        // Keep local summary if summary call fails
      }

      setState((prev) => ({
        ...prev,
        activeDayNumber: Math.min(lessonDayNumber + 1, 30),
        days: prev.days.map((d) =>
          d.dayNumber === lessonDayNumber
            ? {
                ...d,
                status: "COMPLETED",
                score: totalScore,
                scoreVerified: true,
                answeredCount: 5,
                strengths,
                mistakesSummary,
                topicsToPractise,
                overallFeedback,
                dateCompleted: new Date().toLocaleDateString()
              }
            : d
        )
      }));
      setSelectedResultsDay(lessonDayNumber);
      setTab("results");
    } finally {
      setFinalizing(false);
    }
  };

  const handleExportJson = () => {
    const blob = new Blob([JSON.stringify(state, null, 2)], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `castellano-diario-history-day-${state.activeDayNumber}.json`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const resultsDay: LessonDayRecord | undefined = state.days.find(
    (d) => d.dayNumber === selectedResultsDay
  );

  const fontStyle = { fontSize: `${Math.round(16 * state.textScale)}px` };

  return (
    <div className="min-h-screen bg-[#FAF6EE] text-[#1F1D1A] flex flex-col" style={fontStyle}>
      <main className="flex-1 w-full max-w-xl mx-auto px-5 py-6 pb-24">
        {tab === "home" && (
          <div className="space-y-5">
            <header>
              <h1 className="text-2xl font-semibold tracking-tight">Castellano Diario</h1>
              <p className="text-[#5C554B] text-sm mt-1">
                Upper A2 → B1 · Everyday Castilian Spanish for Barcelona
              </p>
            </header>

            <section className="bg-[#FFFDF9] border border-[#E0D6C4] rounded-xl p-5 space-y-3">
              <div className="text-xs font-semibold uppercase tracking-wider text-[#A44A2B]">
                Day {activeDay.dayNumber} of 30
              </div>
              <h2 className="text-xl font-semibold">{activeDay.title}</h2>
              <p className="text-[#1F1D1A] leading-relaxed">{activeDay.objective}</p>
              <p className="text-sm text-[#5C554B]">
                5 translation questions · ~5 minutes · marked by ChatGPT (OpenAI Responses API)
              </p>

              <button
                type="button"
                onClick={() => void startOrResumeLesson(activeDay.dayNumber)}
                className="w-full py-3.5 px-4 rounded-xl bg-[#A44A2B] text-white font-medium hover:bg-[#8E3F24] transition-colors cursor-pointer"
              >
                {activeDay.status === "IN_PROGRESS" && activeDay.answeredCount > 0 && activeDay.answeredCount < 5
                  ? `Resume today's lesson (${activeDay.answeredCount}/5 done)`
                  : "Start today's lesson"}
              </button>

              {(healthError || (health && !health.aiConfigured)) && (
                <div className="flex items-center justify-between gap-3 pt-1 text-sm text-[#9B332A]">
                  <span>
                    {healthError
                      ? `Backend offline (${healthError})`
                      : "OPENAI_API_KEY is not configured on the backend yet."}
                  </span>
                  <button
                    type="button"
                    onClick={() => setTab("settings")}
                    className="underline font-medium shrink-0 cursor-pointer"
                  >
                    Settings
                  </button>
                </div>
              )}
            </section>

            <section className="bg-[#F3ECE0] border border-[#E0D6C4] rounded-xl p-5 space-y-3">
              <div className="flex items-center justify-between">
                <span className="font-semibold">Course progress</span>
                <span className="font-semibold text-[#A44A2B]">{completedCount} / 30 days</span>
              </div>
              <div className="w-full h-2 bg-[#FFFDF9] rounded-full overflow-hidden">
                <div
                  className="h-full bg-[#A44A2B]"
                  style={{ width: `${Math.round((completedCount / 30) * 100)}%` }}
                />
              </div>
              <div className="pt-2 border-t border-[#E0D6C4] flex justify-between text-sm">
                <div>
                  <div className="text-[#5C554B]">Last score</div>
                  <div className="font-semibold">
                    {lastScoredDay ? `Day ${lastScoredDay.dayNumber}: ${lastScoredDay.score}/5` : "—"}
                  </div>
                </div>
                <div className="text-right">
                  <div className="text-[#5C554B]">Completion</div>
                  <div className="font-semibold">{Math.round((completedCount / 30) * 100)}%</div>
                </div>
              </div>
              <p className="text-xs text-[#5C554B]">
                Imported history: Days 1–20 and 22 completed; Day 21 partial (2 answered, 3 uncompleted). Next up: Day 23.
              </p>
            </section>

            <section className="bg-[#FFFDF9] border border-[#E0D6C4] rounded-xl p-5 space-y-2">
              <h3 className="font-semibold">Areas being reinforced</h3>
              <ul className="space-y-1 text-sm text-[#5C554B]">
                {state.weakAreas.slice(0, 4).map((w) => (
                  <li key={w.topic}>• {w.topic}</li>
                ))}
              </ul>
              <button
                type="button"
                onClick={() => setTab("progress")}
                className="mt-2 px-4 py-2 rounded-lg border border-[#E0D6C4] text-sm font-medium hover:bg-[#F3ECE0] cursor-pointer"
              >
                View full progress
              </button>
            </section>
          </div>
        )}

        {tab === "lesson" && (
          <div className="space-y-4">
            <div className="flex items-start justify-between gap-3">
              <div>
                <div className="text-xs font-semibold uppercase tracking-wider text-[#A44A2B]">
                  Day {lessonDayNumber}
                </div>
                <h1 className="text-xl font-semibold">
                  {currentLessonDay?.title ?? "Loading lesson..."}
                </h1>
              </div>
              <button
                type="button"
                onClick={() => setTab("home")}
                className="text-sm font-medium text-[#5C554B] underline cursor-pointer"
              >
                Pause
              </button>
            </div>

            <div className="space-y-1.5">
              <div className="flex justify-between text-sm">
                <span className="font-medium">Question {currentQuestionIndex} of 5</span>
                <span className="text-[#5C554B]">
                  {currentLessonDay?.attempts.filter((a) => a.learnerAnswer !== null).length ?? 0} / 5 marked
                </span>
              </div>
              <div className="w-full h-2 bg-[#F3ECE0] rounded-full overflow-hidden">
                <div
                  className="h-full bg-[#A44A2B]"
                  style={{ width: `${(currentQuestionIndex / 5) * 100}%` }}
                />
              </div>
            </div>

            {loadingLesson && (
              <div className="bg-[#FFFDF9] border border-[#E0D6C4] rounded-xl p-6 text-center space-y-2">
                <p className="font-medium">Generating Day {lessonDayNumber}'s five questions...</p>
                <p className="text-sm text-[#5C554B]">Adapting to your weak areas and Barcelona context.</p>
              </div>
            )}

            {lessonError && (
              <div className="bg-[#F9E9E7] border border-[#9B332A]/40 rounded-xl p-5 space-y-3">
                <div className="font-semibold text-[#9B332A]">Could not load lesson</div>
                <p className="text-sm">{lessonError}</p>
                <button
                  type="button"
                  onClick={() => void startOrResumeLesson(lessonDayNumber)}
                  className="px-4 py-2 rounded-lg bg-[#A44A2B] text-white text-sm font-medium cursor-pointer"
                >
                  Retry
                </button>
              </div>
            )}

            {!loadingLesson && !lessonError && currentLessonDay && (
              <>
                {currentLessonDay.grammarExplanation && (
                  <div className="bg-[#F3ECE0] border border-[#E0D6C4] rounded-xl p-4">
                    <div className="flex justify-between items-center">
                      <span className="font-semibold text-sm">Today's grammar note</span>
                      <button
                        type="button"
                        onClick={() => setShowGrammarNote((v) => !v)}
                        className="text-sm text-[#A44A2B] font-medium cursor-pointer"
                      >
                        {showGrammarNote ? "Hide" : "Show"}
                      </button>
                    </div>
                    {showGrammarNote && (
                      <p className="mt-2 text-sm leading-relaxed whitespace-pre-line">
                        {currentLessonDay.grammarExplanation}
                      </p>
                    )}
                  </div>
                )}

                {currentAttempt && (
                  <div className="bg-[#FFFDF9] border border-[#E0D6C4] rounded-xl p-5 space-y-4">
                    <div>
                      <div className="text-xs text-[#5C554B] mb-1">Translate into natural Spanish (Spain):</div>
                      <div className="text-xl font-semibold leading-snug">{currentAttempt.englishPrompt}</div>
                      {currentAttempt.contextNote && (
                        <div className="text-sm text-[#5C554B] mt-1">Context: {currentAttempt.contextNote}</div>
                      )}
                    </div>

                    <div className="flex flex-wrap gap-1.5">
                      {["á", "é", "í", "ó", "ú", "ü", "ñ", "¿", "¡"].map((ch) => (
                        <button
                          key={ch}
                          type="button"
                          disabled={currentAttempt.learnerAnswer !== null || submitting}
                          onClick={() => setAnswerInput((prev) => prev + ch)}
                          className="px-3 py-1.5 rounded-lg border border-[#E0D6C4] bg-[#FAF6EE] font-medium hover:bg-[#F3ECE0] disabled:opacity-50 cursor-pointer"
                        >
                          {ch}
                        </button>
                      ))}
                    </div>

                    <textarea
                      rows={3}
                      value={answerInput}
                      disabled={currentAttempt.learnerAnswer !== null || submitting}
                      onChange={(e) => {
                        setAnswerInput(e.target.value);
                        setSubmitError(null);
                      }}
                      placeholder="Write your Spanish translation here..."
                      className="w-full rounded-xl border border-[#E0D6C4] bg-[#FFFDF9] p-3.5 text-base focus:outline-none focus:border-[#A44A2B]"
                    />

                    {submitError && (
                      <div className="bg-[#F9E9E7] text-[#9B332A] text-sm rounded-lg p-3">
                        {submitError}
                      </div>
                    )}

                    {currentAttempt.learnerAnswer === null && (
                      <button
                        type="button"
                        disabled={submitting || !answerInput.trim()}
                        onClick={() => void handleSubmitAnswer()}
                        className="w-full py-3.5 px-4 rounded-xl bg-[#A44A2B] text-white font-medium hover:bg-[#8E3F24] disabled:opacity-50 cursor-pointer"
                      >
                        {submitting ? "Marking with ChatGPT..." : submitError ? "Retry marking" : "Submit answer"}
                      </button>
                    )}
                  </div>
                )}

                {currentAttempt && currentAttempt.learnerAnswer !== null && (
                  <div
                    className={`rounded-xl border p-5 space-y-3 ${
                      currentAttempt.isCorrect
                        ? "bg-[#E8F3EC] border-[#286342]/40"
                        : "bg-[#F9E9E7] border-[#9B332A]/40"
                    }`}
                  >
                    <div className="flex justify-between items-center">
                      <span
                        className={`font-semibold text-lg ${
                          currentAttempt.isCorrect ? "text-[#286342]" : "text-[#9B332A]"
                        }`}
                      >
                        {currentAttempt.isCorrect ? "Correct (1/1)" : "Needs correction (0/1)"}
                      </span>
                      <span className="text-xs text-[#5C554B]">{currentAttempt.grammarPoint}</span>
                    </div>

                    {currentAttempt.correctedAnswer &&
                      currentAttempt.correctedAnswer.trim() !== currentAttempt.learnerAnswer.trim() && (
                        <div>
                          <div className="text-xs text-[#5C554B]">Corrected Spanish:</div>
                          <div className="font-semibold">{currentAttempt.correctedAnswer}</div>
                        </div>
                      )}

                    <p className="text-sm leading-relaxed">{currentAttempt.explanation}</p>

                    {currentAttempt.optionalNaturalAlternative && (
                      <div>
                        <div className="text-xs text-[#5C554B]">Natural option in Spain:</div>
                        <div className="text-sm font-medium">{currentAttempt.optionalNaturalAlternative}</div>
                      </div>
                    )}

                    <button
                      type="button"
                      disabled={finalizing}
                      onClick={() => void handleNextOrFinish()}
                      className="w-full py-3.5 px-4 rounded-xl bg-[#A44A2B] text-white font-medium hover:bg-[#8E3F24] cursor-pointer"
                    >
                      {finalizing
                        ? "Saving lesson results..."
                        : currentQuestionIndex < 5
                        ? `Next question (${currentQuestionIndex + 1} of 5)`
                        : "Finish & view results"}
                    </button>
                  </div>
                )}
              </>
            )}
          </div>
        )}

        {tab === "results" && resultsDay && (
          <div className="space-y-4">
            <h1 className="text-2xl font-semibold">Day {resultsDay.dayNumber} Results</h1>
            <p className="text-[#5C554B]">{resultsDay.title}</p>

            <div className="bg-[#FFFDF9] border border-[#E0D6C4] rounded-xl p-5 space-y-3">
              <div className="text-xl font-semibold text-[#A44A2B]">
                {resultsDay.scoreVerified && resultsDay.score !== null
                  ? `Score: ${resultsDay.score} / 5`
                  : "Completed topic (prior score unverified)"}
              </div>
              {resultsDay.overallFeedback && <p>{resultsDay.overallFeedback}</p>}

              {resultsDay.strengths.length > 0 && (
                <div className="pt-2 border-t border-[#E0D6C4]">
                  <div className="font-semibold text-sm mb-1">Strengths</div>
                  <ul className="text-sm space-y-1">
                    {resultsDay.strengths.map((s, idx) => (
                      <li key={idx}>• {s}</li>
                    ))}
                  </ul>
                </div>
              )}

              {resultsDay.mistakesSummary.length > 0 && (
                <div className="pt-2 border-t border-[#E0D6C4]">
                  <div className="font-semibold text-sm mb-1">Mistakes to note</div>
                  <ul className="text-sm space-y-1">
                    {resultsDay.mistakesSummary.map((m, idx) => (
                      <li key={idx}>• {m}</li>
                    ))}
                  </ul>
                </div>
              )}

              {resultsDay.topicsToPractise.length > 0 && (
                <div className="pt-2 border-t border-[#E0D6C4]">
                  <div className="font-semibold text-sm mb-1">Topics to practise again</div>
                  <ul className="text-sm space-y-1">
                    {resultsDay.topicsToPractise.map((t, idx) => (
                      <li key={idx}>• {t}</li>
                    ))}
                  </ul>
                </div>
              )}
            </div>

            {resultsDay.attempts.length > 0 && (
              <div className="space-y-3">
                <h2 className="text-lg font-semibold">Question-by-question review</h2>
                {resultsDay.attempts.map((a) => (
                  <div key={a.questionIndex} className="bg-[#F3ECE0] border border-[#E0D6C4] rounded-xl p-4 space-y-1.5">
                    <div className="flex justify-between text-sm font-semibold">
                      <span>Question {a.questionIndex}</span>
                      <span className={a.isCorrect ? "text-[#286342]" : "text-[#9B332A]"}>
                        {a.isCorrect ? "1 / 1" : "0 / 1"}
                      </span>
                    </div>
                    <div className="font-medium">{a.englishPrompt}</div>
                    <div className="text-sm">Your answer: {a.learnerAnswer}</div>
                    {a.correctedAnswer && a.correctedAnswer !== a.learnerAnswer && (
                      <div className="text-sm font-semibold text-[#286342]">Corrected: {a.correctedAnswer}</div>
                    )}
                    {a.explanation && <p className="text-sm text-[#5C554B]">{a.explanation}</p>}
                  </div>
                ))}
              </div>
            )}

            <div className="flex gap-3">
              <button
                type="button"
                onClick={() => setTab("progress")}
                className="flex-1 py-3 rounded-xl border border-[#E0D6C4] font-medium cursor-pointer"
              >
                Progress
              </button>
              <button
                type="button"
                onClick={() => setTab("home")}
                className="flex-1 py-3 rounded-xl bg-[#A44A2B] text-white font-medium cursor-pointer"
              >
                Home
              </button>
            </div>
          </div>
        )}

        {tab === "progress" && (
          <div className="space-y-5">
            <h1 className="text-2xl font-semibold">Learning Progress</h1>

            <div className="grid grid-cols-3 gap-3 bg-[#FFFDF9] border border-[#E0D6C4] rounded-xl p-4">
              <div>
                <div className="text-xs text-[#5C554B]">Completed</div>
                <div className="text-lg font-semibold">{completedCount} / 30</div>
              </div>
              <div className="text-center">
                <div className="text-xs text-[#5C554B]">Verified avg</div>
                <div className="text-lg font-semibold text-[#A44A2B]">
                  {verifiedAverage ? `${verifiedAverage}/5` : "—"}
                </div>
              </div>
              <div className="text-right">
                <div className="text-xs text-[#5C554B]">Next up</div>
                <div className="text-lg font-semibold">Day {state.activeDayNumber}</div>
              </div>
            </div>

            <div className="bg-[#FFFDF9] border border-[#E0D6C4] rounded-xl p-5 space-y-2">
              <h2 className="font-semibold">Weak grammar areas</h2>
              {state.weakAreas.map((w) => (
                <div key={w.topic} className="text-sm">
                  <div className="font-medium">• {w.topic}</div>
                  <div className="text-[#5C554B] pl-3">{w.note}</div>
                </div>
              ))}
            </div>

            {allMistakes.length > 0 && (
              <div className="bg-[#FFFDF9] border border-[#E0D6C4] rounded-xl p-5 space-y-3">
                <h2 className="font-semibold">History of previous mistakes</h2>
                {allMistakes.slice(0, 8).map((m, idx) => (
                  <div key={idx} className="text-sm border-t first:border-t-0 border-[#E0D6C4] pt-2 first:pt-0">
                    <div className="text-xs text-[#5C554B]">Day {m.dayNumber} · {m.attempt.grammarPoint}</div>
                    <div className="text-[#9B332A]">Your answer: {m.attempt.learnerAnswer}</div>
                    <div className="text-[#286342] font-medium">Correction: {m.attempt.correctedAnswer}</div>
                  </div>
                ))}
              </div>
            )}

            <div className="space-y-2">
              <h2 className="text-lg font-semibold">30-day course log</h2>
              <div className="bg-[#FFFDF9] border border-[#E0D6C4] rounded-xl divide-y divide-[#E0D6C4]">
                {state.days.map((d) => {
                  const statusLabel =
                    d.status === "COMPLETED" && d.scoreVerified && d.score !== null
                      ? `${d.score}/5`
                      : d.status === "COMPLETED"
                      ? "Done (unverified)"
                      : d.status === "PARTIAL_HISTORICAL"
                      ? `Partial (${d.answeredCount}/5)`
                      : d.status === "IN_PROGRESS"
                      ? `In progress (${d.answeredCount}/5)`
                      : d.dayNumber === state.activeDayNumber
                      ? "Up next"
                      : "Upcoming";
                  return (
                    <button
                      key={d.dayNumber}
                      type="button"
                      disabled={d.status === "NOT_STARTED"}
                      onClick={() => {
                        setSelectedResultsDay(d.dayNumber);
                        setTab("results");
                      }}
                      className="w-full text-left px-4 py-3 flex items-center justify-between gap-3 hover:bg-[#FAF6EE] disabled:hover:bg-transparent cursor-pointer disabled:cursor-default"
                    >
                      <div>
                        <div className="font-medium text-sm">Day {d.dayNumber} · {d.title}</div>
                        <div className="text-xs text-[#5C554B]">{d.phase}</div>
                      </div>
                      <span className="text-xs font-semibold shrink-0 text-[#A44A2B]">{statusLabel}</span>
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        )}

        {tab === "settings" && (
          <div className="space-y-5">
            <h1 className="text-2xl font-semibold">Settings & Android APK</h1>

            <div className="bg-[#FFFDF9] border border-[#E0D6C4] rounded-xl p-5 space-y-3">
              <h2 className="font-semibold">AI connection status</h2>
              {checkingHealth ? (
                <p className="text-sm text-[#5C554B]">Checking backend...</p>
              ) : health ? (
                <div className="flex items-start gap-2 text-sm">
                  {health.aiConfigured ? (
                    <CheckCircle2 className="w-5 h-5 text-[#286342] shrink-0 mt-0.5" />
                  ) : (
                    <AlertCircle className="w-5 h-5 text-[#9B332A] shrink-0 mt-0.5" />
                  )}
                  <div>
                    <div className="font-medium">
                      {health.aiConfigured
                        ? `Connected · OpenAI Responses API ready (${health.model})`
                        : "Backend running, but OPENAI_API_KEY is not configured yet"}
                    </div>
                    <p className="text-[#5C554B] mt-0.5">
                      OpenAI credentials stay strictly on the server and are never included in the Android APK.
                    </p>
                  </div>
                </div>
              ) : (
                <p className="text-sm text-[#9B332A]">Backend unreachable: {healthError}</p>
              )}

              <button
                type="button"
                onClick={() => void checkHealth()}
                className="px-4 py-2 rounded-lg border border-[#E0D6C4] text-sm font-medium hover:bg-[#F3ECE0] cursor-pointer"
              >
                Re-check AI connection
              </button>
            </div>

            <div className="bg-[#FFFDF9] border border-[#E0D6C4] rounded-xl p-5 space-y-3">
              <h2 className="font-semibold">Android app connection</h2>
              <p className="text-sm text-[#5C554B]">
                The complete Kotlin + Jetpack Compose project lives in <code className="bg-[#F3ECE0] px-1 rounded">/android</code> with a GitHub Actions workflow in <code className="bg-[#F3ECE0] px-1 rounded">.github/workflows/build-apk.yml</code>.
              </p>
              <div className="text-sm bg-[#F3ECE0] rounded-lg p-3 space-y-1">
                <div className="font-medium">Backend URL for Android Settings:</div>
                <div className="break-all font-mono text-xs">{window.location.origin}/</div>
              </div>

              {health?.authRequired && (
                <div>
                  <label className="block text-sm font-medium mb-1">Optional backend bearer token</label>
                  <input
                    type="password"
                    value={bearerToken}
                    onChange={(e) => setBearerToken(e.target.value)}
                    placeholder="Enter BACKEND_AUTH_TOKEN"
                    className="w-full rounded-lg border border-[#E0D6C4] px-3 py-2 text-sm"
                  />
                </div>
              )}
            </div>

            <div className="bg-[#F3ECE0] border border-[#E0D6C4] rounded-xl p-5 space-y-2">
              <div className="flex justify-between font-semibold text-sm">
                <span>Text size</span>
                <span className="text-[#A44A2B]">{Math.round(state.textScale * 100)}%</span>
              </div>
              <input
                type="range"
                min={0.9}
                max={1.3}
                step={0.1}
                value={state.textScale}
                onChange={(e) =>
                  setState((prev) => ({ ...prev, textScale: Number(e.target.value) }))
                }
                className="w-full accent-[#A44A2B]"
              />
            </div>

            <div className="bg-[#FFFDF9] border border-[#E0D6C4] rounded-xl p-5 space-y-3">
              <h2 className="font-semibold">Learning data</h2>
              <button
                type="button"
                onClick={handleExportJson}
                className="w-full py-2.5 px-4 rounded-xl border border-[#E0D6C4] text-sm font-medium flex items-center justify-center gap-2 hover:bg-[#F3ECE0] cursor-pointer"
              >
                <Download className="w-4 h-4" /> Export learning history (JSON)
              </button>

              {!confirmResetOpen ? (
                <button
                  type="button"
                  onClick={() => setConfirmResetOpen(true)}
                  className="w-full py-2.5 px-4 rounded-xl bg-[#9B332A] text-white text-sm font-medium flex items-center justify-center gap-2 cursor-pointer"
                >
                  <RotateCcw className="w-4 h-4" /> Reset course progress
                </button>
              ) : (
                <div className="border border-[#9B332A]/40 bg-[#F9E9E7] rounded-xl p-4 space-y-2">
                  <p className="text-sm font-medium">Choose how to reset:</p>
                  <div className="flex flex-col gap-2">
                    <button
                      type="button"
                      onClick={() => {
                        setState(createInitialSeedState(false));
                        setConfirmResetOpen(false);
                      }}
                      className="py-2 px-3 rounded-lg bg-[#A44A2B] text-white text-sm font-medium cursor-pointer"
                    >
                      Restore Day 23 baseline (Days 1–22 imported)
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setState(createInitialSeedState(true));
                        setConfirmResetOpen(false);
                      }}
                      className="py-2 px-3 rounded-lg bg-[#9B332A] text-white text-sm font-medium cursor-pointer"
                    >
                      Erase all and start at Day 1
                    </button>
                    <button
                      type="button"
                      onClick={() => setConfirmResetOpen(false)}
                      className="py-1.5 text-sm text-[#5C554B] cursor-pointer"
                    >
                      Cancel
                    </button>
                  </div>
                </div>
              )}
            </div>
          </div>
        )}
      </main>

      <nav className="fixed bottom-0 inset-x-0 bg-[#FFFDF9] border-t border-[#E0D6C4]">
        <div className="max-w-xl mx-auto grid grid-cols-3">
          <button
            type="button"
            onClick={() => setTab("home")}
            className={`py-3 flex flex-col items-center gap-1 text-xs font-medium cursor-pointer ${
              tab === "home" || tab === "lesson" || tab === "results" ? "text-[#A44A2B]" : "text-[#5C554B]"
            }`}
          >
            <BookOpen className="w-5 h-5" />
            <span>Home</span>
          </button>
          <button
            type="button"
            onClick={() => setTab("progress")}
            className={`py-3 flex flex-col items-center gap-1 text-xs font-medium cursor-pointer ${
              tab === "progress" ? "text-[#A44A2B]" : "text-[#5C554B]"
            }`}
          >
            <BarChart3 className="w-5 h-5" />
            <span>Progress</span>
          </button>
          <button
            type="button"
            onClick={() => setTab("settings")}
            className={`py-3 flex flex-col items-center gap-1 text-xs font-medium cursor-pointer ${
              tab === "settings" ? "text-[#A44A2B]" : "text-[#5C554B]"
            }`}
          >
            <Settings className="w-5 h-5" />
            <span>Settings</span>
          </button>
        </div>
      </nav>
    </div>
  );
}
