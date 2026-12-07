export type LessonStatus = "NOT_STARTED" | "IN_PROGRESS" | "COMPLETED" | "PARTIAL_HISTORICAL";

export interface QuestionAttempt {
  questionIndex: number;
  englishPrompt: string;
  grammarPoint: string;
  contextNote: string;
  learnerAnswer: string | null;
  correctedAnswer: string | null;
  explanation: string | null;
  optionalNaturalAlternative: string | null;
  isCorrect: boolean | null;
  score: number | null;
  errorCategory: string | null;
}

export interface LessonDayRecord {
  dayNumber: number;
  title: string;
  phase: string;
  objective: string;
  grammarExplanation: string;
  status: LessonStatus;
  score: number | null;
  scoreVerified: boolean;
  answeredCount: number;
  strengths: string[];
  mistakesSummary: string[];
  topicsToPractise: string[];
  overallFeedback: string;
  dateCompleted: string | null;
  attempts: QuestionAttempt[];
}

export interface WeakAreaRecord {
  topic: string;
  note: string;
  occurrenceCount: number;
}

export interface StoredProgressState {
  activeDayNumber: number;
  textScale: number;
  days: LessonDayRecord[];
  weakAreas: WeakAreaRecord[];
  draft: {
    dayNumber: number;
    questionIndex: number;
    text: string;
  };
}

const CURRICULUM_TITLES: Array<{ dayNumber: number; title: string; phase: string; objective: string }> = [
  { dayNumber: 1, title: "Ser and Estar in Everyday Life", phase: "Days 1–7: Core sentence building", objective: "Choose accurately between ser and estar for identity, location, and temporary states." },
  { dayNumber: 2, title: "Present Tense & Daily Routines", phase: "Days 1–7: Core sentence building", objective: "Build clear present-tense sentences with yo, tú, él/ella, and ellos/ellas." },
  { dayNumber: 3, title: "Por and Para in Context", phase: "Days 1–7: Core sentence building", objective: "Use por and para naturally in work and everyday errands." },
  { dayNumber: 4, title: "Talking About Completed Past Events", phase: "Days 1–7: Core sentence building", objective: "Describe what HAPPENED yesterday or last weekend." },
  { dayNumber: 5, title: "Common Irregular Verbs in Daily Chat", phase: "Days 1–7: Core sentence building", objective: "Use tener, hacer, poder, querer, decir, and venir smoothly." },
  { dayNumber: 6, title: "Basic Past Narration & Connectors", phase: "Days 1–7: Core sentence building", objective: "Connect short past events clearly with luego, después, and entonces." },
  { dayNumber: 7, title: "Core Building Review", phase: "Days 1–7: Core sentence building", objective: "Consolidate ser/estar, por/para, and core irregular verbs." },
  { dayNumber: 8, title: "Setting the Scene: WAS HAPPENING", phase: "Days 8–14: Past events", objective: "Describe background actions and habits in the past." },
  { dayNumber: 9, title: "Completed Actions: HAPPENED", phase: "Days 8–14: Past events", objective: "Narrate finished events and specific moments cleanly." },
  { dayNumber: 10, title: "WAS HAPPENING vs HAPPENED Together", phase: "Days 8–14: Past events", objective: "Combine background actions with completed events." },
  { dayNumber: 11, title: "Earlier Past Events: HAD ALREADY HAPPENED", phase: "Days 8–14: Past events", objective: "Express what HAD ALREADY HAPPENED before another past event." },
  { dayNumber: 12, title: "Choosing Between Past Forms", phase: "Days 8–14: Past events", objective: "Pick accurately between WAS HAPPENING, HAPPENED, and HAD ALREADY HAPPENED." },
  { dayNumber: 13, title: "Sequencing Events in Stories", phase: "Days 8–14: Past events", objective: "Tell coherent stories about travel or work in clear order." },
  { dayNumber: 14, title: "Describing Real Experiences", phase: "Days 8–14: Past events", objective: "Practise natural Castilian past storytelling." },
  { dayNumber: 15, title: "Real Conditions & Future Plans", phase: "Days 15–21: Hypothetical situations & wishes", objective: "Use Si + present + future for likely plans." },
  { dayNumber: 16, title: "The Conditional: Would Do", phase: "Days 15–21: Hypothetical situations & wishes", objective: "Talk about what someone would do in daily situations." },
  { dayNumber: 17, title: "Unlikely Situations: If I Had...", phase: "Days 15–21: Hypothetical situations & wishes", objective: "Use Si tuviera..., compraría... with explicit subject pronouns." },
  { dayNumber: 18, title: "Practising Hypotheticals in Daily Life", phase: "Days 15–21: Hypothetical situations & wishes", objective: "Apply Si + hypothetical past + conditional to work and travel." },
  { dayNumber: 19, title: "Present Wishes with Ojalá", phase: "Days 15–21: Hypothetical situations & wishes", objective: "Express present wishes using Ojalá + imperfect subjunctive." },
  { dayNumber: 20, title: "Past Regrets with Ojalá Hubiera", phase: "Days 15–21: Hypothetical situations & wishes", objective: "Express past regrets using Ojalá hubiera + past participle." },
  { dayNumber: 21, title: "Combining Hypotheticals, Wishes & Regrets", phase: "Days 15–21: Hypothetical situations & wishes", objective: "Switch smoothly between likely conditions, present wishes, and past regrets." },
  { dayNumber: 22, title: "Polite Requests in Everyday Spain", phase: "Days 22–28: Practical everyday communication", objective: "Use podrías, te importaría, and me gustaría naturally." },
  { dayNumber: 23, title: "Making Suggestions & Everyday Preferences", phase: "Days 22–28: Practical everyday communication", objective: "Suggest plans naturally in Spain using ¿qué te parece si...?, ¿te apetece...?, and deberías..., while keeping gender and accents accurate." },
  { dayNumber: 24, title: "Explaining Reasons with Porque and Como", phase: "Days 22–28: Practical everyday communication", objective: "Explain causes naturally with como at the start and porque in the middle." },
  { dayNumber: 25, title: "Contrasting Ideas with Aunque", phase: "Days 22–28: Practical everyday communication", objective: "Use aunque to contrast ideas in everyday Barcelona life." },
  { dayNumber: 26, title: "Expressing Opinions Naturally", phase: "Days 22–28: Practical everyday communication", objective: "Share opinions politely using creo que, me parece que, and prefiero." },
  { dayNumber: 27, title: "Longer Everyday Conversations", phase: "Days 22–28: Practical everyday communication", objective: "Combine reasons, polite requests, and past context in longer sentences." },
  { dayNumber: 28, title: "Real-Life Scenarios in Barcelona", phase: "Days 22–28: Practical everyday communication", objective: "Handle appointments, flat issues, restaurants, and travel changes." },
  { dayNumber: 29, title: "Mixed Grammar Consolidation", phase: "Days 29–30: Consolidation", objective: "Review past distinctions, irregular participles, hypotheticals, and polite requests." },
  { dayNumber: 30, title: "Final Practical B1 Readiness Assessment", phase: "Days 29–30: Consolidation", objective: "Final adaptive five-question evaluation targeting your weak areas." }
];

export function createInitialSeedState(startFreshDay1 = false): StoredProgressState {
  const days: LessonDayRecord[] = CURRICULUM_TITLES.map((item) => {
    if (startFreshDay1) {
      return {
        ...item,
        grammarExplanation: "",
        status: "NOT_STARTED",
        score: null,
        scoreVerified: false,
        answeredCount: 0,
        strengths: [],
        mistakesSummary: [],
        topicsToPractise: [],
        overallFeedback: "",
        dateCompleted: null,
        attempts: []
      };
    }

    if (item.dayNumber <= 18) {
      return {
        ...item,
        grammarExplanation: "",
        status: "COMPLETED",
        score: null,
        scoreVerified: false,
        answeredCount: 5,
        strengths: ["Topic completed prior to app import."],
        mistakesSummary: [],
        topicsToPractise: [],
        overallFeedback: "Completed topic (prior score not recorded).",
        dateCompleted: "Prior to import",
        attempts: []
      };
    }

    if (item.dayNumber === 19) {
      return {
        ...item,
        grammarExplanation: "Use Ojalá + imperfect subjunctive (tuviera, pudiera, estuviera) for present wishes.",
        status: "COMPLETED",
        score: 5,
        scoreVerified: true,
        answeredCount: 5,
        strengths: ["Accurate present wishes with Ojalá + imperfect subjunctive."],
        mistakesSummary: [],
        topicsToPractise: ["Revise subjunctive forms in longer sentences."],
        overallFeedback: "5/5 verified result on present wishes with Ojalá.",
        dateCompleted: "Prior to import",
        attempts: []
      };
    }

    if (item.dayNumber === 20) {
      return {
        ...item,
        grammarExplanation: "Use Ojalá + hubiera + past participle for past regrets.",
        status: "COMPLETED",
        score: 5,
        scoreVerified: true,
        answeredCount: 5,
        strengths: ["Accurate past regrets with Ojalá hubiera + past participle."],
        mistakesSummary: [],
        topicsToPractise: ["Watch irregular past participles (hecho, visto, puesto, vuelto)."],
        overallFeedback: "5/5 verified result on past regrets.",
        dateCompleted: "Prior to import",
        attempts: []
      };
    }

    if (item.dayNumber === 21) {
      return {
        ...item,
        grammarExplanation: "Combine Si tuviera..., compraría..., Ojalá tuviera..., and Ojalá hubiera + past participle.",
        status: "PARTIAL_HISTORICAL",
        score: null,
        scoreVerified: false,
        answeredCount: 2,
        strengths: ["First two answers submitted correctly."],
        mistakesSummary: ["Three questions were not completed."],
        topicsToPractise: ["Conditional and subjunctive combinations."],
        overallFeedback: "Partial lesson: 2 correct answers submitted; 3 questions not completed.",
        dateCompleted: null,
        attempts: [
          {
            questionIndex: 1,
            englishPrompt: "Imported Day 21 question 1 (hypothetical/wish)",
            grammarPoint: "Hypotheticals & wishes",
            contextNote: "Imported record",
            learnerAnswer: "(Verified correct prior to import)",
            correctedAnswer: "(Verified correct prior to import)",
            explanation: "First question of Day 21 answered correctly.",
            optionalNaturalAlternative: "",
            isCorrect: true,
            score: 1,
            errorCategory: "none"
          },
          {
            questionIndex: 2,
            englishPrompt: "Imported Day 21 question 2 (hypothetical/wish)",
            grammarPoint: "Hypotheticals & wishes",
            contextNote: "Imported record",
            learnerAnswer: "(Verified correct prior to import)",
            correctedAnswer: "(Verified correct prior to import)",
            explanation: "Second question of Day 21 answered correctly; 3 remaining not completed.",
            optionalNaturalAlternative: "",
            isCorrect: true,
            score: 1,
            errorCategory: "none"
          }
        ]
      };
    }

    if (item.dayNumber === 22) {
      return {
        ...item,
        grammarExplanation: "Use ¿Podrías...?, ¿Te importaría...? and Me gustaría... for polite requests in Spain.",
        status: "COMPLETED",
        score: 4,
        scoreVerified: true,
        answeredCount: 5,
        strengths: ["Four fully correct polite requests using podrías, te importaría, and me gustaría."],
        mistakesSummary: ["One minor gender error: un mesa instead of una mesa."],
        topicsToPractise: ["Noun gender agreement (el/un vs la/una)."],
        overallFeedback: "4/5 verified result. Strong polite requests with one gender error (una mesa).",
        dateCompleted: "Prior to import",
        attempts: [
          {
            questionIndex: 5,
            englishPrompt: "Imported Day 22 polite request involving a table (mesa)",
            grammarPoint: "Polite requests & noun gender",
            contextNote: "Restaurant in Spain",
            learnerAnswer: "... un mesa ...",
            correctedAnswer: "... una mesa ...",
            explanation: "Mesa is feminine in Spanish, so use una mesa instead of un mesa.",
            optionalNaturalAlternative: "",
            isCorrect: false,
            score: 0,
            errorCategory: "grammar_error"
          }
        ]
      };
    }

    return {
      ...item,
      grammarExplanation: "",
      status: "NOT_STARTED",
      score: null,
      scoreVerified: false,
      answeredCount: 0,
      strengths: [],
      mistakesSummary: [],
      topicsToPractise: [],
      overallFeedback: "",
      dateCompleted: null,
      attempts: []
    };
  });

  const weakAreas: WeakAreaRecord[] = startFreshDay1
    ? []
    : [
        { topic: "Choosing the correct past tense", note: "WAS HAPPENING vs HAPPENED vs HAD ALREADY HAPPENED.", occurrenceCount: 2 },
        { topic: "Irregular past participles", note: "Forms such as hecho, visto, dicho, puesto, escrito, vuelto.", occurrenceCount: 2 },
        { topic: "Accents and spelling", note: "Written accents on past forms, future/conditional endings, and question words.", occurrenceCount: 2 },
        { topic: "Natural Spanish phrasing", note: "Everyday Spain expressions and word order.", occurrenceCount: 1 },
        { topic: "Conditional and subjunctive structures", note: "Combining Si tuviera..., compraría... and Ojalá structures.", occurrenceCount: 2 },
        { topic: "Noun gender agreement", note: "Recorded on Day 22: un mesa instead of una mesa.", occurrenceCount: 1 }
      ];

  return {
    activeDayNumber: startFreshDay1 ? 1 : 23,
    textScale: 1,
    days,
    weakAreas,
    draft: { dayNumber: 0, questionIndex: 0, text: "" }
  };
}
