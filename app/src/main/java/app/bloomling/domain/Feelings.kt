package app.bloomling.domain

import kotlinx.serialization.Serializable

/**
 * A finer feeling inside a mood (#6), after Plutchik's wheel: each mood opens into its nuances, from mild
 * to strong, and the blends of two. A mark can hold several, from any mood, so a day of joy with a pinch of worry
 * is told as it was. Built-in feelings are kept by [key] ("joy.delight"); one's own as "own:<name>" (#5).
 */
data class Feeling(val key: String, val mood: Mood, val ru: String, val en: String) {
    val title get() = tr(ru, en)
}

/** A feeling or state the user named, filed under a mood (#5). */
@Serializable
data class OwnFeel(val name: String, val mood: Mood)

object Feelings {
    private fun f(m: Mood, k: String, ru: String, en: String) = Feeling("${m.sheet}.$k", m, ru, en)

    val all: List<Feeling> = listOf(
        f(Mood.JOY, "delight", "восторг", "delight"),
        f(Mood.JOY, "glee", "веселье", "glee"),
        f(Mood.JOY, "hope", "надежда", "hope"),
        f(Mood.JOY, "love", "любовь", "love"),
        f(Mood.JOY, "thanks", "благодарность", "gratitude"),
        f(Mood.JOY, "pride", "гордость", "pride"),
        f(Mood.JOY, "relief", "облегчение", "relief"),
        f(Mood.JOY, "interest", "интерес", "interest"),
        f(Mood.JOY, "wait", "предвкушение", "anticipation"),
        f(Mood.JOY, "wonder", "изумление", "wonder"),

        f(Mood.CALM, "serene", "безмятежность", "serenity"),
        f(Mood.CALM, "trust", "доверие", "trust"),
        f(Mood.CALM, "accept", "принятие", "acceptance"),
        f(Mood.CALM, "tender", "нежность", "tenderness"),
        f(Mood.CALM, "cosy", "уют", "cosiness"),
        f(Mood.CALM, "content", "удовлетворение", "contentment"),
        f(Mood.CALM, "focus", "сосредоточенность", "focus"),
        f(Mood.CALM, "safe", "защищённость", "safety"),

        f(Mood.LOVE, "warm", "теплота", "warmth"),
        f(Mood.LOVE, "close", "близость", "closeness"),
        f(Mood.LOVE, "care", "забота", "care"),
        f(Mood.LOVE, "touched", "умиление", "being touched"),
        f(Mood.LOVE, "kind", "доброта", "kindness"),
        f(Mood.LOVE, "compassion", "сочувствие", "compassion"),
        f(Mood.LOVE, "attached", "привязанность", "attachment"),
        f(Mood.LOVE, "crush", "влюблённость", "being in love"),

        f(Mood.SPARK, "curious", "любопытство", "curiosity"),
        f(Mood.SPARK, "keen", "увлечённость", "enthusiasm"),
        f(Mood.SPARK, "awake", "бодрость", "vigour"),
        f(Mood.SPARK, "thrill", "азарт", "thrill"),
        f(Mood.SPARK, "admire", "восхищение", "admiration"),
        f(Mood.SPARK, "sure", "уверенность", "confidence"),
        f(Mood.SPARK, "resolve", "решимость", "resolve"),
        f(Mood.SPARK, "insight", "озарение", "insight"),

        f(Mood.SAD, "sorrow", "печаль", "sorrow"),
        f(Mood.SAD, "longing", "тоска", "longing"),
        f(Mood.SAD, "lonely", "одиночество", "loneliness"),
        f(Mood.SAD, "letdown", "разочарование", "disappointment"),
        f(Mood.SAD, "regret", "сожаление", "regret"),
        f(Mood.SAD, "hurt", "обида", "hurt"),
        f(Mood.SAD, "nostalgia", "ностальгия", "nostalgia"),
        f(Mood.SAD, "guilt", "вина", "guilt"),
        f(Mood.SAD, "grief", "горе", "grief"),

        f(Mood.ANXIOUS, "worry", "беспокойство", "worry"),
        f(Mood.ANXIOUS, "nerves", "волнение", "nervousness"),
        f(Mood.ANXIOUS, "fear", "страх", "fear"),
        f(Mood.ANXIOUS, "unsure", "неуверенность", "insecurity"),
        f(Mood.ANXIOUS, "confused", "растерянность", "confusion"),
        f(Mood.ANXIOUS, "shame", "стыд", "shame"),
        f(Mood.ANXIOUS, "tense", "напряжение", "tension"),
        f(Mood.ANXIOUS, "awe", "трепет", "awe"),
        f(Mood.ANXIOUS, "panic", "паника", "panic"),

        f(Mood.ANGRY, "irritated", "раздражение", "irritation"),
        f(Mood.ANGRY, "annoyed", "досада", "annoyance"),
        f(Mood.ANGRY, "outrage", "возмущение", "outrage"),
        f(Mood.ANGRY, "rage", "ярость", "rage"),
        f(Mood.ANGRY, "envy", "зависть", "envy"),
        f(Mood.ANGRY, "jealous", "ревность", "jealousy"),
        f(Mood.ANGRY, "disgust", "отвращение", "disgust"),
        f(Mood.ANGRY, "contempt", "презрение", "contempt"),
        f(Mood.ANGRY, "impatient", "нетерпение", "impatience"),

        f(Mood.APATHY, "bored", "скука", "boredom"),
        f(Mood.APATHY, "empty", "опустошённость", "emptiness"),
        f(Mood.APATHY, "numb", "оцепенение", "numbness"),
        f(Mood.APATHY, "indifferent", "равнодушие", "indifference"),
        f(Mood.APATHY, "weary", "усталость", "weariness"),
        f(Mood.APATHY, "burnout", "выгорание", "burnout"),
        f(Mood.APATHY, "hopeless", "безнадёжность", "hopelessness"),
    )

    private val byKey = all.associateBy { it.key }

    fun of(m: Mood) = all.filter { it.mood == m }

    const val OWN = "own:"
    fun ownKey(name: String) = OWN + name

    /** A kept key as a feeling: built-in, or one's own (still listed in settings or not – the word stays in old marks). */
    fun find(key: String, own: List<OwnFeel>): Feeling? = byKey[key] ?: if (key.startsWith(OWN)) {
        val name = key.removePrefix(OWN)
        Feeling(key, own.firstOrNull { it.name == name }?.mood ?: Mood.CALM, name, name)
    } else null

    /** The feelings of a mood for the picker: the built-in ones and one's own. */
    fun offered(m: Mood, own: List<OwnFeel>) = of(m) + own.filter { it.mood == m }.map { Feeling(ownKey(it.name), m, it.name, it.name) }
}
