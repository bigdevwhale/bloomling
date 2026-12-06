package app.bloomling.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Words(val ru: String, val en: String) {
    val text get() = tr(ru, en)
}

@Serializable
data class Species(
    val key: String,
    val ru: String,
    val en: String,
    val gift: Gift,
    val rarity: Int = 0,
    val season: String = "",
    val cond: String = "",
    val treat: String = "",
    val house: String = "",
    val aboutRu: String = "",
    val aboutEn: String = "",
    val storyRu: String = "",
    val storyEn: String = "",
    val riddleRu: String = "",
    val riddleEn: String = "",
) {
    val title get() = tr(ru, en)
    val about get() = tr(aboutRu, aboutEn)
    val story get() = tr(storyRu, storyEn)
    val riddle get() = tr(riddleRu, riddleEn)
    val seasonOf: Season? get() = Season.entries.firstOrNull { it.name == season }
    /** Parsed once. */
    val rule: Rule by lazy { Rule.parse(cond) }
}

@Serializable
data class House(val key: String, val ru: String, val en: String, val gift: Gift) {
    val title get() = tr(ru, en)
}

@Serializable
data class GiftText(
    val key: Gift,
    val ru: String,
    val en: String,
    val lineRu: String = "",
    val lineEn: String = "",
    val questions: List<Words> = emptyList(),
    val help: List<Words> = emptyList(),
    val react: Map<Mood, List<Words>> = emptyMap(),
    val letter: List<Words> = emptyList(),
) {
    val title get() = tr(ru, en)
    val line get() = tr(lineRu, lineEn)
}

@Serializable
data class CatalogData(val species: List<Species> = emptyList(), val houses: List<House> = emptyList(), val gifts: List<GiftText> = emptyList())

/** Everything that comes with the app: 300 species, 100 houses, the gifts' words. Loaded from assets/catalog.json. */
object Catalog {
    @Volatile private var data = CatalogData()
    private var bySpecies: Map<String, Species> = emptyMap()
    private var byHouse: Map<String, House> = emptyMap()
    private var byGift: Map<Gift, GiftText> = emptyMap()

    val species get() = data.species
    val houses get() = data.houses
    val gifts get() = data.gifts
    val loaded get() = data.species.isNotEmpty()

    fun load(text: String) {
        val d = Json { ignoreUnknownKeys = true }.decodeFromString(CatalogData.serializer(), text)
        bySpecies = d.species.associateBy { it.key }
        byHouse = d.houses.associateBy { it.key }
        byGift = d.gifts.associateBy { it.key }
        data = d
    }

    fun load(ctx: android.content.Context) {
        if (loaded) return
        load(ctx.assets.open("catalog.json").bufferedReader().use { it.readText() })
    }

    fun sp(key: String): Species? = bySpecies[key]
    fun house(key: String): House? = byHouse[key]
    fun gift(g: Gift): GiftText = byGift[g] ?: GiftText(g, g.name, g.name)
}

val Gift.text get() = Catalog.gift(this)

/** Treats, each loved by some species. */
enum class Treat(val ru: String, val en: String, val price: Int) {
    honey("Мёд", "Honey", 6), berries("Ягоды", "Berries", 5), nuts("Орехи", "Nuts", 5), mint("Мятный чай", "Mint tea", 4),
    apple("Яблоко", "Apple", 4), cookie("Печенье", "Cookies", 5), seeds("Семечки", "Seeds", 3), carrot("Морковка", "Carrot", 4),
    mushroom("Грибочек", "Mushroom", 5), pear("Груша", "Pear", 4), bun("Булочка с маком", "Poppy-seed bun", 6), clover("Клевер", "Clover", 3);

    val title get() = tr(ru, en)
    val pic get() = "treat_$name"
}

/** Hats for the companion: hat_0..15, and garden things: decor_0..15. */
data class Item(val key: String, val ru: String, val en: String, val price: Int) {
    val title get() = tr(ru, en)
    val isHat get() = key.startsWith("hat_")
}

object Shop {
    val hats = listOf(
        Item("hat_0", "Соломенная шляпка", "Straw hat", 30), Item("hat_1", "Шапочка с помпоном", "Pompom beanie", 35),
        Item("hat_2", "Венок из ромашек", "Daisy crown", 40), Item("hat_3", "Беретик", "Little beret", 30),
        Item("hat_4", "Бумажная корона", "Paper crown", 25), Item("hat_5", "Зелёный бантик", "Green bow", 20),
        Item("hat_6", "Шляпка-жёлудь", "Acorn cap", 25), Item("hat_7", "Колпак звездочёта", "Stargazer's hat", 60),
        Item("hat_8", "Ушанка", "Earflap hat", 45), Item("hat_9", "Цилиндр", "Top hat", 55),
        Item("hat_10", "Осенний венок", "Autumn wreath", 40), Item("hat_11", "Бескозырка", "Sailor cap", 45),
        Item("hat_12", "Веточка сакуры", "Cherry sprig", 35), Item("hat_13", "Зюйдвестка", "Rain hat", 50),
        Item("hat_14", "Венок из клевера", "Clover crown", 30), Item("hat_15", "Ночной колпак", "Nightcap", 35),
    )
    val decor = listOf(
        Item("decor_0", "Купальня для птиц", "Birdbath", 60), Item("decor_1", "Скамейка", "Bench", 70),
        Item("decor_2", "Фонарь", "Lantern", 50), Item("decor_3", "Скворечник", "Birdhouse", 55),
        Item("decor_4", "Лейка", "Watering can", 35), Item("decor_5", "Тачка с тыквой", "Barrow with a pumpkin", 65),
        Item("decor_6", "Каменная стенка", "Stone wall", 45), Item("decor_7", "Качели", "Swing", 90),
        Item("decor_8", "Шезлонг", "Deck chair", 60), Item("decor_9", "Каменный фонарь", "Stone lantern", 70),
        Item("decor_10", "Улей", "Beehive", 80), Item("decor_11", "Указатель", "Signpost", 40),
        Item("decor_12", "Прудик", "Little pond", 100), Item("decor_13", "Арка с розами", "Rose arch", 120),
        Item("decor_14", "Флажки", "Bunting", 40), Item("decor_15", "Флюгер", "Weather vane", 75),
    )
    fun item(key: String) = (hats + decor).firstOrNull { it.key == key }
}
