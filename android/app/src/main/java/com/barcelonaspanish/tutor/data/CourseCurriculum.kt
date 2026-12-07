package com.barcelonaspanish.tutor.data

data class DayTopic(
    val dayNumber: Int,
    val title: String,
    val phase: String,
    val objective: String
)

object CourseCurriculum {
    val days: List<DayTopic> = listOf(
        DayTopic(1, "Ser and Estar in Everyday Life", "Days 1–7: Core sentence building", "Choose accurately between ser and estar for identity, location, and temporary states."),
        DayTopic(2, "Present Tense & Daily Routines", "Days 1–7: Core sentence building", "Build clear present-tense sentences with yo, tú, él/ella, and ellos/ellas."),
        DayTopic(3, "Por and Para in Context", "Days 1–7: Core sentence building", "Use por and para naturally in work and everyday errands."),
        DayTopic(4, "Talking About Completed Past Events", "Days 1–7: Core sentence building", "Describe what HAPPENED yesterday or last weekend."),
        DayTopic(5, "Common Irregular Verbs in Daily Chat", "Days 1–7: Core sentence building", "Use tener, hacer, poder, querer, decir, and venir smoothly."),
        DayTopic(6, "Basic Past Narration & Connectors", "Days 1–7: Core sentence building", "Connect short past events clearly with luego, después, and entonces."),
        DayTopic(7, "Core Building Review", "Days 1–7: Core sentence building", "Consolidate ser/estar, por/para, and core irregular verbs."),
        DayTopic(8, "Setting the Scene: WAS HAPPENING", "Days 8–14: Past events", "Describe background actions and habits in the past."),
        DayTopic(9, "Completed Actions: HAPPENED", "Days 8–14: Past events", "Narrate finished events and specific moments cleanly."),
        DayTopic(10, "WAS HAPPENING vs HAPPENED Together", "Days 8–14: Past events", "Combine background actions with completed events."),
        DayTopic(11, "Earlier Past Events: HAD ALREADY HAPPENED", "Days 8–14: Past events", "Express what HAD ALREADY HAPPENED before another past event."),
        DayTopic(12, "Choosing Between Past Forms", "Days 8–14: Past events", "Pick accurately between WAS HAPPENING, HAPPENED, and HAD ALREADY HAPPENED."),
        DayTopic(13, "Sequencing Events in Stories", "Days 8–14: Past events", "Tell coherent stories about travel or work in clear order."),
        DayTopic(14, "Describing Real Experiences", "Days 8–14: Past events", "Practise natural Castilian past storytelling."),
        DayTopic(15, "Real Conditions & Future Plans", "Days 15–21: Hypothetical situations & wishes", "Use Si + present + future for likely plans."),
        DayTopic(16, "The Conditional: Would Do", "Days 15–21: Hypothetical situations & wishes", "Talk about what someone would do in daily situations."),
        DayTopic(17, "Unlikely Situations: If I Had...", "Days 15–21: Hypothetical situations & wishes", "Use Si tuviera..., compraría... with explicit subject pronouns."),
        DayTopic(18, "Practising Hypotheticals in Daily Life", "Days 15–21: Hypothetical situations & wishes", "Apply Si + hypothetical past + conditional to work and travel."),
        DayTopic(19, "Present Wishes with Ojalá", "Days 15–21: Hypothetical situations & wishes", "Express present wishes using Ojalá + imperfect subjunctive."),
        DayTopic(20, "Past Regrets with Ojalá Hubiera", "Days 15–21: Hypothetical situations & wishes", "Express past regrets using Ojalá hubiera + past participle."),
        DayTopic(21, "Combining Hypotheticals, Wishes & Regrets", "Days 15–21: Hypothetical situations & wishes", "Switch smoothly between likely conditions, present wishes, and past regrets."),
        DayTopic(22, "Polite Requests in Everyday Spain", "Days 22–28: Practical everyday communication", "Use podrías, te importaría, and me gustaría naturally."),
        DayTopic(23, "Making Suggestions & Everyday Preferences", "Days 22–28: Practical everyday communication", "Suggest plans naturally in Spain using ¿qué te parece si...?, ¿te apetece...?, and deberías..., while keeping gender and accents accurate."),
        DayTopic(24, "Explaining Reasons with Porque and Como", "Days 22–28: Practical everyday communication", "Explain causes naturally with como at the start and porque in the middle."),
        DayTopic(25, "Contrasting Ideas with Aunque", "Days 22–28: Practical everyday communication", "Use aunque to contrast ideas in everyday Barcelona life."),
        DayTopic(26, "Expressing Opinions Naturally", "Days 22–28: Practical everyday communication", "Share opinions politely using creo que, me parece que, and prefiero."),
        DayTopic(27, "Longer Everyday Conversations", "Days 22–28: Practical everyday communication", "Combine reasons, polite requests, and past context in longer sentences."),
        DayTopic(28, "Real-Life Scenarios in Barcelona", "Days 22–28: Practical everyday communication", "Handle appointments, flat issues, restaurants, and travel changes."),
        DayTopic(29, "Mixed Grammar Consolidation", "Days 29–30: Consolidation", "Review past distinctions, irregular participles, hypotheticals, and polite requests."),
        DayTopic(30, "Final Practical B1 Readiness Assessment", "Days 29–30: Consolidation", "Final adaptive five-question evaluation targeting your weak areas.")
    )

    fun forDay(dayNumber: Int): DayTopic =
        days.firstOrNull { it.dayNumber == dayNumber }
            ?: DayTopic(dayNumber, "Day $dayNumber Practical Spanish", "Consolidation", "Practise everyday Castilian Spanish.")
}
