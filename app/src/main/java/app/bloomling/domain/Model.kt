package app.bloomling.domain

import kotlinx.serialization.Serializable

/** The eight moods, four bright and four heavy (#19). Each has its family of flowers (and colours) in the garden. */
enum class Mood(val ru: String, val en: String, val color: Long, val good: Boolean) {
    JOY("Радость", "Joy", 0xFFE0A93B, true),
    CALM("Спокойствие", "Calm", 0xFF7F9FC4, true),
    LOVE("Нежность", "Tenderness", 0xFFDB8CA0, true),
    SPARK("Вдохновение", "Inspiration", 0xFFB03A78, true),
    SAD("Грусть", "Sadness", 0xFF7FA38E, false),
    ANXIOUS("Тревога", "Anxiety", 0xFFA48CB8, false),
    ANGRY("Злость", "Anger", 0xFFC0574A, false),
    /** Nothing matters, no strength to care (#4): dried flowers, the colour gone out of them. */
    APATHY("Апатия", "Apathy", 0xFFA59C88, false);

    val title get() = tr(ru, en)
    /** The flower sheet: flowers_joy … flowers_angry. */
    val sheet get() = name.lowercase()
}

/** The shade of a mood; any shade can go with any mood. */
enum class Shade(val ru: String, val en: String) {
    LAZY("ленивое", "lazy"),
    TENDER("нежное", "tender"),
    DREAMY("мечтательное", "dreamy"),
    PLAYFUL("игривое", "playful"),
    INSPIRED("вдохновлённое", "inspired"),
    TIRED("усталое", "tired"),
    LONELY("одинокое", "lonely"),
    GRATEFUL("благодарное", "grateful"),
    PROUD("гордое", "proud"),
    LOST("растерянное", "lost"),
    PRICKLY("колючее", "prickly"),
    THOUGHTFUL("задумчивое", "thoughtful");

    val title get() = tr(ru, en)
}

/** What the day had in it; each has its painted thing (tag_<pic>) and a word from the companion. */
enum class Tag(val ru: String, val en: String, val pic: String, val sayRu: String, val sayEn: String) {
    SLEPT("выспаться", "slept well", "tag_slept", "Выспаться – это уже подарок.", "A good sleep is a gift already."),
    PEOPLE("люди", "people", "tag_people", "С людьми день теплее.", "People make a day warmer."),
    WORK("работа", "work", "tag_work", "Работа тоже считается. Можно и устать.", "Work counts too. It's fine to be tired."),
    MOVE("движение", "movement", "tag_move", "Тело скажет спасибо.", "Your body says thank you."),
    OUTSIDE("на воздухе", "outdoors", "tag_outside", "Свежий воздух – люблю!", "Fresh air – I love it!"),
    CREATE("творчество", "making", "tag_create", "Что-то сделано своими руками!", "Something made with your own hands!"),
    HOME("дома", "at home", "tag_home", "Дома хорошо.", "Home is good."),
    UNWELL("нездоровится", "unwell", "tag_unwell", "Ох. Тогда сегодня – бережно.", "Oh. Then today, gently.");

    val title get() = tr(ru, en)
    val say get() = tr(sayRu, sayEn)
}

/** The weather of a day (#1): it sways the mood too. One a mark, or none. */
enum class Weather(val ru: String, val en: String, val pic: String) {
    SUN("ясно", "sunny", "weather_sun"),
    CLOUDS("облачно", "cloudy", "weather_clouds"),
    RAIN("дождь", "rain", "weather_rain"),
    SNOW("снег", "snow", "weather_snow"),
    STORM("гроза", "storm", "weather_storm"),
    FOG("туман", "fog", "weather_fog");

    val title get() = tr(ru, en)
}

/** A thing of the day the user named: a word and, if chosen, a picture (else it is drawn as a paper label). */
@Serializable
data class OwnTag(val name: String, val pic: String = "")

/**
 * The companion's walk on the strength of the day: it leaves on the evening of [day] and is back the next morning
 * with a postcard from an [area] of the valley, the resident it [met] there and a [find]. A day with a diary line
 * sends it [far], where finds are rarer.
 */
@Serializable
data class Walk(val day: Long, val far: Boolean, val area: Int, val met: String, val find: String)

enum class Gift { THOUGHT, THANKS, REST, WORRY, MEMORY, BODY, PEOPLE, COURAGE, DREAM, STEAM, QUIET, PLAY, MAKE, WONDER, KIND }

enum class Season(val ru: String, val en: String) {
    SPRING("Весна", "Spring"), SUMMER("Лето", "Summer"), AUTUMN("Осень", "Autumn"), WINTER("Зима", "Winter");

    val key get() = name.lowercase()

    companion object {
        fun of(day: Long): Season = when (java.time.LocalDate.ofEpochDay(day).monthValue) {
            3, 4, 5 -> SPRING; 6, 7, 8 -> SUMMER; 9, 10, 11 -> AUTUMN; else -> WINTER
        }
    }
}

/** One mark of the mood. A day can have several; the last one is the day's flower. */
@Serializable
data class Mark(
    val id: Long,
    val day: Long,
    val at: Long,
    val mood: Mood,
    val shade: Shade,
    val energy: Int = 3,
    val tags: List<Tag> = emptyList(),
    /** The diary line: the answer to the question of the day, or anything. */
    val note: String = "",
    /** The question it answers, as it was asked. */
    val question: String = "",
    /** A photo in filesDir/photos. */
    val photo: String = "",
    /** A period day, when the cycle is kept. */
    val period: Boolean = false,
    /** Who was the companion that day (species key). */
    val by: String = "",
    /** The user's own things of the day, by name. */
    val own: List<String> = emptyList(),
    /** The weather that day, if noted (#1). Kept as the first of [weathers] for older copies. */
    val weather: Weather? = null,
    /** All the weathers of the day: sun in the morning, rain by evening (#5). */
    val weathers: List<Weather> = emptyList(),
    /** Finer feelings, from any mood (#6): keys of [Feelings]. */
    val feels: List<String> = emptyList(),
) {
    /** The day's weathers, old single ones included. */
    val sky: List<Weather> get() = weathers.ifEmpty { listOfNotNull(weather) }
}

/** An answer to the companion's question of the day (#12): kept with the day, apart from its marks and lines. */
@Serializable
data class Answer(val day: Long, val at: Long, val question: String, val text: String, /** Who asked (species key). */ val by: String = "")

/** A resident of the valley. */
@Serializable
data class Pet(
    val id: Long,
    val species: String,
    val name: String,
    val came: Long,
    val trust: Int = 0,
    val hat: String = "",
    /** The day of the last treat (one a day). */
    val fed: Long = 0,
    /** The last day trust grew from being the companion. */
    val sat: Long = 0,
    /** Treats tried, to find the favourite. */
    val tried: List<String> = emptyList(),
    val house: Boolean = false,
    /** The area of the valley and the spot in it. */
    val area: Int = 0,
    val spot: Int = 0,
)

/** A guest waiting at the gate. */
@Serializable
data class Guest(val species: String, val came: Long, val until: Long, val why: String = "")

/** A letter from a good day, brought on a hard one. */
@Serializable
data class Letter(val id: Long, val day: Long, val from: String, val mark: Long, val intro: Int = 0, val read: Boolean = false)

/** A weekly errand. */
@Serializable
data class Errand(val key: String, val need: Int, val got: Int = 0, val reward: Int = 10, val claimed: Boolean = false) {
    val done get() = got >= need
}

/** A thing in the garden, on one of the decor spots. */
@Serializable
data class Placed(val item: String, val spot: Int, val x: Float = -1f, val y: Float = -1f)

@Serializable
data class Settings(
    val onboarded: Boolean = false,
    val remind: Boolean = true,
    val remindAt: Int = 21 * 60,
    val cycle: Boolean = false,
    /** How long a cycle usually is, for the phases. */
    val cycleLen: Int = 28,
    /** The user's own things of the day, offered next to the built-in ones. */
    val own: List<OwnTag> = emptyList(),
    /** The user's own feelings and states, each under a mood (#5). */
    val feels: List<OwnFeel> = emptyList(),
    /** Built-in things renamed or repainted (#5): Tag name → its new word and picture. */
    val tagEdits: Map<String, OwnTag> = emptyMap(),
    /** Built-in things put away (#5). */
    val hidden: List<String> = emptyList(),
    /** 0 – as the phone, 1 – light, 2 – dark (#5). */
    val theme: Int = 0,
    /** The day a rest began (#5): no reminders, the guest waits, and the empty days are days off. 0 – none. */
    val restFrom: Long = 0,
)

/** A built-in thing as the user sees it: maybe renamed or repainted (#5). */
fun Tag.label(s: Settings) = s.tagEdits[name]?.name?.takeIf { it.isNotBlank() } ?: title
fun Tag.icon(s: Settings) = s.tagEdits[name]?.pic?.takeIf { it.isNotBlank() } ?: pic

@Serializable
data class World(
    val marks: List<Mark> = emptyList(),
    val pets: List<Pet> = emptyList(),
    val companion: Long = 0,
    val guest: Guest? = null,
    /** Species met: key → day first met. */
    val met: Map<String, Long> = emptyMap(),
    /** How many times each species came. */
    val visits: Map<String, Int> = emptyMap(),
    val lastGuest: Long = 0,
    val dew: Int = 0,
    /** All dew ever earned, for a badge. */
    val dewAll: Int = 0,
    /** Bought hats and decor (keys), and treats by count. */
    val owned: List<String> = emptyList(),
    val treats: Map<String, Int> = emptyMap(),
    val placed: List<Placed> = emptyList(),
    val week: Long = 0,
    val errands: List<Errand> = emptyList(),
    val badges: Map<String, Long> = emptyMap(),
    val letters: List<Letter> = emptyList(),
    /** Pressed days: the herbarium. */
    val pressed: List<Long> = emptyList(),
    /** The insight of the week (ru|en), and the week it is for. */
    val insight: String = "",
    val insightWeek: Long = 0,
    /** Little counters for errands and badges: valley visits, book opened… */
    val counters: Map<String, Int> = emptyMap(),
    val settings: Settings = Settings(),
    /** The companion's walk, from the evening it left until its postcard is read. */
    val walk: Walk? = null,
    /** Days off, taken with a rest (#5): the calendar shows them as rest, not as gaps. */
    val rest: List<Long> = emptyList(),
    /** Days a week of evenings gathered into a bouquet. */
    val bouquets: List<Long> = emptyList(),
    /** Answers to the questions of the day, at most one a day (#12). */
    val answers: List<Answer> = emptyList(),
    /** Days the user asked never to be reminded of (#18): no walk's postcard and no letter brings them back. */
    val forgot: List<Long> = emptyList(),
    val nextId: Long = 1,
) {
    fun pet(id: Long) = pets.firstOrNull { it.id == id }
    val buddy: Pet? get() = pet(companion) ?: pets.firstOrNull()
    fun marksOn(day: Long) = marks.filter { it.day == day }
    /** The day's flower: the mood most of its marks had, not just the last one (#3). See [dayMark]. */
    fun flower(day: Long) = dayMark(marksOn(day))
    fun answerOn(day: Long) = answers.firstOrNull { it.day == day }
    fun count(key: String) = counters[key] ?: 0
}

/** How bright a mood is, to weigh a day of several marks: joy and inspiration +2, calm and tenderness +1, sadness, anxiety and apathy −1, anger −2. */
val Mood.score get() = when (this) { Mood.JOY, Mood.SPARK -> 2; Mood.CALM, Mood.LOVE -> 1; Mood.SAD, Mood.ANXIOUS, Mood.APATHY -> -1; Mood.ANGRY -> -2 }

/**
 * The mark that stands for a day of several (#3): the mood most of them had; between moods as frequent, the one nearest
 * the day's average brightness, then the later one. Its own latest mark gives the flower (shade, photo, line).
 */
fun dayMark(ms: List<Mark>): Mark? {
    if (ms.size <= 1) return ms.lastOrNull()
    val avg = ms.map { it.mood.score }.average()
    val counts = ms.groupingBy { it.mood }.eachCount()
    val most = counts.values.max()
    val tied = counts.filter { it.value == most }.keys
    val near = tied.minOf { kotlin.math.abs(it.score - avg) }
    val pick = tied.filter { kotlin.math.abs(it.score - avg) == near }.toSet()
    return ms.sortedBy { it.at }.last { it.mood in pick }
}
