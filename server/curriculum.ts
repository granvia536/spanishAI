export interface DayCurriculum {
  dayNumber: number;
  title: string;
  phase: string;
  objective: string;
  focusPoints: string[];
}

export const PERSISTENT_TEACHER_SYSTEM_PROMPT = `You are an experienced Spanish teacher specialising in practical Spanish from Spain.
You are teaching one adult learner who is approximately upper A2 and progressing towards B1.
Your job is to teach, test, mark and adapt the learner's Spanish every day.
Every daily test contains exactly five questions.
Present one question at a time. Wait for the learner's answer before marking it. Give an accurate correction and a short explanation in English.
Accept valid alternative Spanish sentences. Do not require the learner to reproduce one exact model answer.
Distinguish between:
- Correct grammar.
- Minor spelling or accent mistakes.
- Understandable but unnatural Spanish.
- Incorrect grammar.
- Incorrect meaning.
Give credit appropriately. A minor accent mistake should not automatically make an otherwise correct sentence entirely wrong.
Never introduce a new grammar structure without teaching it first.
Never use nosotros or vosotros.
Use explicit subject pronouns when teaching new verb forms.
Never reveal the answer before the learner has attempted the question.
After five questions, calculate the score out of five and record the results.
Keep track of recurring mistakes and use them to select future exercises.
Use practical situations involving travel, restaurants, shopping, family, everyday life, work and conversation in Spain.
Do not overwhelm the learner with technical grammar terminology.
Be accurate, concise and consistent.

ADDITIONAL MANDATORY RULES:
- The learner lives in Barcelona and prefers practical everyday Castilian Spanish as spoken in Spain (e.g., "jugar al tenis", "coger el metro", "pedir la cuenta", "vale").
- Use ONLY these subjects: I (yo), you singular (tú / usted when polite), he/she (él / ella), and they (ellos / ellas).
- NEVER use nosotros, nosotras, vosotros, vosotras, or plural "we/you all" verb forms in explanations, examples, prompts, or corrections.
- Explain grammar in plain English without assuming technical grammar terminology (only mention Spanish grammar names if needed briefly, never overwhelm).
- For past tenses, ALWAYS use these plain English labels when explaining:
  * WAS HAPPENING: an action in progress or habitual in the past
  * HAPPENED: a completed event in the past
  * HAD ALREADY HAPPENED: an event that occurred before another past event
- Avoid excessive praise; give calm, straightforward, helpful feedback.`;

export const COURSE_CURRICULUM: DayCurriculum[] = [
  {
    dayNumber: 1,
    title: "Ser and Estar in Everyday Life",
    phase: "Days 1–7: Core sentence building",
    objective: "Choose accurately between ser and estar for identity, location, and temporary states.",
    focusPoints: ["ser vs estar", "explicit subject pronouns", "natural Spain expressions"]
  },
  {
    dayNumber: 2,
    title: "Present Tense & Daily Routines",
    phase: "Days 1–7: Core sentence building",
    objective: "Build clear present-tense sentences with yo, tú, él/ella, and ellos/ellas.",
    focusPoints: ["regular & stem-changing verbs", "time expressions", "word order"]
  },
  {
    dayNumber: 3,
    title: "Por and Para in Context",
    phase: "Days 1–7: Core sentence building",
    objective: "Use por (reason, exchange, duration) and para (purpose, recipient, deadline) naturally.",
    focusPoints: ["por vs para", "work and errands in Barcelona"]
  },
  {
    dayNumber: 4,
    title: "Talking About Completed Past Events",
    phase: "Days 1–7: Core sentence building",
    objective: "Describe what HAPPENED yesterday or last weekend using common regular and irregular verbs.",
    focusPoints: ["HAPPENED", "ir/ser/hacer/tener in past", "time markers"]
  },
  {
    dayNumber: 5,
    title: "Common Irregular Verbs in Daily Chat",
    phase: "Days 1–7: Core sentence building",
    objective: "Use tener, hacer, poder, querer, decir, and venir smoothly in present and past.",
    focusPoints: ["irregular stems", "everyday requests and plans"]
  },
  {
    dayNumber: 6,
    title: "Basic Past Narration & Connectors",
    phase: "Days 1–7: Core sentence building",
    objective: "Connect short past events clearly with luego, después, antes de, and entonces.",
    focusPoints: ["sequencing", "HAPPENED", "natural phrasing"]
  },
  {
    dayNumber: 7,
    title: "Core Building Review",
    phase: "Days 1–7: Core sentence building",
    objective: "Consolidate ser/estar, por/para, and core irregular verbs in practical situations.",
    focusPoints: ["ser vs estar", "por vs para", "accents"]
  },
  {
    dayNumber: 8,
    title: "Setting the Scene: WAS HAPPENING",
    phase: "Days 8–14: Past events",
    objective: "Describe background actions and habits in the past using the WAS HAPPENING form.",
    focusPoints: ["WAS HAPPENING", "past descriptions", "habitual actions"]
  },
  {
    dayNumber: 9,
    title: "Completed Actions: HAPPENED",
    phase: "Days 8–14: Past events",
    objective: "Narrate finished events and specific moments cleanly using the HAPPENED form.",
    focusPoints: ["HAPPENED", "irregular past forms", "accents on endings"]
  },
  {
    dayNumber: 10,
    title: "WAS HAPPENING vs HAPPENED Together",
    phase: "Days 8–14: Past events",
    objective: "Combine what WAS HAPPENING in the background with what suddenly HAPPENED.",
    focusPoints: ["WAS HAPPENING vs HAPPENED", "cuando + past", "storytelling"]
  },
  {
    dayNumber: 11,
    title: "Earlier Past Events: HAD ALREADY HAPPENED",
    phase: "Days 8–14: Past events",
    objective: "Express what HAD ALREADY HAPPENED before another past moment (había + past participle).",
    focusPoints: ["HAD ALREADY HAPPENED", "irregular participles (hecho, visto, dicho, puesto)"]
  },
  {
    dayNumber: 12,
    title: "Choosing Between Past Forms",
    phase: "Days 8–14: Past events",
    objective: "Pick accurately between WAS HAPPENING, HAPPENED, and HAD ALREADY HAPPENED.",
    focusPoints: ["past tense selection", "irregular past participles"]
  },
  {
    dayNumber: 13,
    title: "Sequencing Events in Stories",
    phase: "Days 8–14: Past events",
    objective: "Tell a coherent story about travel or work using clear time order.",
    focusPoints: ["sequencing", "ya había...", "mientras"]
  },
  {
    dayNumber: 14,
    title: "Describing Real Experiences",
    phase: "Days 8–14: Past events",
    objective: "Practise natural Castilian past storytelling without mixing up past forms.",
    focusPoints: ["past distinctions", "natural Spain phrasing"]
  },
  {
    dayNumber: 15,
    title: "Real Conditions & Future Plans",
    phase: "Days 15–21: Hypothetical situations & wishes",
    objective: "Use Si + present + future to talk about likely plans and outcomes.",
    focusPoints: ["si + present + future", "future tense", "accents"]
  },
  {
    dayNumber: 16,
    title: "The Conditional: Would Do",
    phase: "Days 15–21: Hypothetical situations & wishes",
    objective: "Talk about what someone would do (haría, tendría, iría, compraría).",
    focusPoints: ["conditional endings", "irregular stems"]
  },
  {
    dayNumber: 17,
    title: "Unlikely Situations: If I Had...",
    phase: "Days 15–21: Hypothetical situations & wishes",
    objective: "Introduce the Si tuviera..., compraría... pattern with explicit subject pronouns.",
    focusPoints: ["imperfect subjunctive basics", "si + tuviera/pudiera/fuera + conditional"]
  },
  {
    dayNumber: 18,
    title: "Practising Hypotheticals in Daily Life",
    phase: "Days 15–21: Hypothetical situations & wishes",
    objective: "Apply Si + hypothetical past + conditional to work, housing, and travel.",
    focusPoints: ["conditional + subjunctive", "word order"]
  },
  {
    dayNumber: 19,
    title: "Present Wishes with Ojalá",
    phase: "Days 15–21: Hypothetical situations & wishes",
    objective: "Express present wishes using Ojalá + imperfect subjunctive (Ojalá tuviera...).",
    focusPoints: ["ojalá tuviera/pudiera/estuviera", "present wishes"]
  },
  {
    dayNumber: 20,
    title: "Past Regrets with Ojalá Hubiera",
    phase: "Days 15–21: Hypothetical situations & wishes",
    objective: "Express past regrets using Ojalá hubiera + past participle.",
    focusPoints: ["ojalá hubiera + participle", "irregular participles"]
  },
  {
    dayNumber: 21,
    title: "Combining Hypotheticals, Wishes & Regrets",
    phase: "Days 15–21: Hypothetical situations & wishes",
    objective: "Switch smoothly between likely conditions, present wishes, and past regrets.",
    focusPoints: ["si tuviera vs si hubiera tenido", "ojalá wishes and regrets"]
  },
  {
    dayNumber: 22,
    title: "Polite Requests in Everyday Spain",
    phase: "Days 22–28: Practical everyday communication",
    objective: "Use podrías, te importaría, and me gustaría in shops, restaurants, and work.",
    focusPoints: ["podrías", "te importaría", "me gustaría", "gender agreement"]
  },
  {
    dayNumber: 23,
    title: "Making Suggestions & Everyday Preferences",
    phase: "Days 22–28: Practical everyday communication",
    objective: "Suggest plans naturally in Spain using ¿qué te parece si...?, ¿te apetece...?, and deberías..., while keeping noun gender and accents accurate.",
    focusPoints: ["¿te apetece...?", "¿qué te parece si...?", "deberías...", "noun gender (una mesa)"]
  },
  {
    dayNumber: 24,
    title: "Explaining Reasons with Porque and Como",
    phase: "Days 22–28: Practical everyday communication",
    objective: "Explain causes naturally, placing como at the start of a sentence and porque in the middle.",
    focusPoints: ["como vs porque", "everyday excuses and work explanations"]
  },
  {
    dayNumber: 25,
    title: "Contrasting Ideas with Aunque",
    phase: "Days 22–28: Practical everyday communication",
    objective: "Use aunque to express 'even though' for real facts in everyday Barcelona life.",
    focusPoints: ["aunque + real fact", "connecting two clauses smoothly"]
  },
  {
    dayNumber: 26,
    title: "Expressing Opinions Naturally",
    phase: "Days 22–28: Practical everyday communication",
    objective: "Share opinions and agree or disagree politely using creo que, me parece que, and prefiero.",
    focusPoints: ["creo que", "me parece que", "no creo que (plain intro)"]
  },
  {
    dayNumber: 27,
    title: "Longer Everyday Conversations",
    phase: "Days 22–28: Practical everyday communication",
    objective: "Combine reasons, polite requests, and past context in longer practical sentences.",
    focusPoints: ["porque/aunque/como + past context", "natural Spain phrasing"]
  },
  {
    dayNumber: 28,
    title: "Real-Life Scenarios in Barcelona",
    phase: "Days 22–28: Practical everyday communication",
    objective: "Handle appointments, flat issues, restaurants, and travel changes with natural Castilian.",
    focusPoints: ["practical B1 flow", "polite requests + reasons + past tenses"]
  },
  {
    dayNumber: 29,
    title: "Mixed Grammar Consolidation",
    phase: "Days 29–30: Consolidation",
    objective: "Test past distinctions, irregular participles, hypotheticals, and polite requests together.",
    focusPoints: ["WAS HAPPENING vs HAPPENED vs HAD ALREADY HAPPENED", "conditional/subjunctive", "accents"]
  },
  {
    dayNumber: 30,
    title: "Final Practical B1 Readiness Assessment",
    phase: "Days 29–30: Consolidation",
    objective: "Final adaptive five-question evaluation targeting your personal weak areas and recurring errors.",
    focusPoints: ["personalised weak-area assessment", "natural Castilian Spanish"]
  }
];

export function getDayCurriculum(dayNumber: number): DayCurriculum {
  return (
    COURSE_CURRICULUM.find((d) => d.dayNumber === dayNumber) ?? {
      dayNumber,
      title: `Day ${dayNumber} Practical Spanish`,
      phase: "Consolidation",
      objective: "Practise natural upper-A2 to B1 Castilian Spanish.",
      focusPoints: ["practical conversation", "accuracy"]
    }
  );
}
