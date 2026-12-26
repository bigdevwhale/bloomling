package app.bloomling.domain

/**
 * The flower of a mark: the mood picks the family (and the sheet flowers_<mood>), the shade picks the flower
 * (flower_<mood>_<shade index>). Names follow tools/gen_art.py FLOWERS.
 */
object Flowers {
    private val NAMES: Map<Mood, List<Pair<String, String>>> = mapOf(
        Mood.JOY to listOf(
            "Сонный подсолнух" to "Drowsy sunflower", "Персиковая роза" to "Peach rose", "Энотера" to "Evening primrose",
            "Бархатец" to "Marigold", "Подсолнух" to "Sunflower", "Лютик" to "Buttercup", "Жёлтый тюльпан" to "Yellow tulip",
            "Календула" to "Calendula", "Тигровая лилия" to "Tiger lily", "Нарцисс" to "Daffodil",
            "Цветущая опунция" to "Flowering prickly pear", "Пижма" to "Tansy",
        ),
        Mood.CALM to listOf(
            "Лаванда" to "Lavender", "Ромашка" to "Daisy", "Незабудки" to "Forget-me-nots", "Василёк" to "Cornflower",
            "Дельфиниум" to "Delphinium", "Пролеска" to "Bluebell", "Ирис" to "Iris", "Белый клевер" to "White clover",
            "Агапантус" to "Agapanthus", "Цикорий" to "Chicory", "Мордовник" to "Globe thistle", "Колокольчик" to "Harebell",
        ),
        Mood.LOVE to listOf(
            "Сонный пион" to "Drowsy peony", "Ранункулюс" to "Ranunculus", "Ветка вишни" to "Cherry twig",
            "Дицентра" to "Bleeding heart", "Мальва" to "Hollyhock", "Розовый тюльпан" to "Pink tulip", "Магнолия" to "Magnolia",
            "Турецкая гвоздика" to "Sweet william", "Эремурус" to "Foxtail lily", "Японская анемона" to "Japanese anemone",
            "Дикая роза" to "Dog rose", "Астранция" to "Astrantia",
        ),
        Mood.SPARK to listOf(
            "Гибискус" to "Hibiscus", "Цикламен" to "Cyclamen", "Страстоцвет" to "Passion flower", "Фуксия" to "Fuchsia",
            "Иван-чай" to "Fireweed", "Космея" to "Cosmos", "Орхидея" to "Orchid", "Цинния" to "Zinnia", "Люпин" to "Lupin",
            "Монарда" to "Bee balm", "Цветущий артишок" to "Artichoke in flower", "Рябчик" to "Fritillary",
        ),
        Mood.SAD to listOf(
            "Кактус-бочонок" to "Barrel cactus", "Кактус с розовым цветком" to "Cactus in bloom", "Лунный кактус" to "Moon cactus",
            "Заячьи ушки" to "Bunny-ear cactus", "Кактус-свеча" to "Column cactus", "Алоэ" to "Aloe", "Крошка-кактус" to "Tiny cactus",
            "Эхеверия" to "Echeveria", "Сагуаро" to "Saguaro", "Жемчужная нить" to "String of pearls",
            "Золотой кактус" to "Golden barrel", "Хавортия" to "Haworthia",
        ),
        Mood.ANXIOUS to listOf(
            "Пушица" to "Cotton grass", "Душистый горошек" to "Sweet pea", "Одуванчик" to "Dandelion clock",
            "Трясунка" to "Quaking grass", "Наперстянка" to "Foxglove", "Облетающий мак" to "Shedding poppy",
            "Чертополох" to "Thistle", "Нигелла" to "Love-in-a-mist", "Ворсянка" to "Teasel", "Ломонос" to "Wild clematis",
            "Колючий куст" to "Thistle bush", "Аквилегия" to "Columbine",
        ),
        Mood.ANGRY to listOf(
            "Герань" to "Geranium", "Алая роза" to "Red rose", "Анемона" to "Anemone", "Красный тюльпан" to "Red tulip",
            "Книфофия" to "Red-hot poker", "Поникший мак" to "Bowed poppy", "Амариллис" to "Amaryllis",
            "Красный клевер" to "Red clover", "Гладиолус" to "Gladiolus", "Амарант" to "Amaranth",
            "Шиповник" to "Wild rose", "Георгин" to "Dahlia",
        ),
        Mood.APATHY to listOf(
            "Поникший папоротник" to "Drooping fern", "Сухая гортензия" to "Dried hydrangea", "Пампасная трава" to "Pampas grass",
            "Зайцехвост" to "Bunny tails", "Лунник" to "Honesty", "Увядший тюльпан" to "Wilted tulip", "Колосок" to "Wheat ear",
            "Бессмертник" to "Everlasting", "Коровяк" to "Mullein", "Перекати-поле" to "Tumbleweed",
            "Синеголовник" to "Sea holly", "Цинерария" to "Dusty miller",
        ),
    )

    fun name(m: Mood, s: Shade): String = NAMES.getValue(m)[s.ordinal].let { tr(it.first, it.second) }
    /** Both names, Russian and English. */
    fun names(m: Mood, s: Shade): Pair<String, String> = NAMES.getValue(m)[s.ordinal]
    fun pic(m: Mood, s: Shade) = "flower_${m.sheet}_${s.ordinal}"
    fun bud(m: Mood) = "stage_" + when (m) {
        Mood.JOY -> 2; Mood.CALM -> 3; Mood.SAD -> 4; Mood.ANXIOUS -> 5; Mood.ANGRY -> 6; Mood.APATHY -> 8; Mood.LOVE -> 9; Mood.SPARK -> 10
    }
    const val SPROUT = "stage_0"
    const val SEEDLING = "stage_1"
    const val SOIL = "stage_7"

    /** How a flower looks: in bloom from the evening it was planted. */
    @Suppress("UNUSED_PARAMETER")
    fun look(mark: Mark, today: Long): String = pic(mark.mood, mark.shade)

    /** The four shades that suit a mood best, offered first; the rest are a tap away. */
    val FIT: Map<Mood, List<Shade>> = mapOf(
        Mood.JOY to listOf(Shade.INSPIRED, Shade.PLAYFUL, Shade.GRATEFUL, Shade.PROUD),
        Mood.CALM to listOf(Shade.TENDER, Shade.LAZY, Shade.DREAMY, Shade.THOUGHTFUL),
        Mood.LOVE to listOf(Shade.TENDER, Shade.GRATEFUL, Shade.DREAMY, Shade.PLAYFUL),
        Mood.SPARK to listOf(Shade.INSPIRED, Shade.PLAYFUL, Shade.PROUD, Shade.DREAMY),
        Mood.SAD to listOf(Shade.TIRED, Shade.LONELY, Shade.TENDER, Shade.LOST),
        Mood.ANXIOUS to listOf(Shade.LOST, Shade.PRICKLY, Shade.TIRED, Shade.THOUGHTFUL),
        Mood.ANGRY to listOf(Shade.PRICKLY, Shade.TIRED, Shade.PROUD, Shade.LONELY),
        Mood.APATHY to listOf(Shade.LAZY, Shade.TIRED, Shade.LONELY, Shade.LOST),
    )

    val ALL: List<Pair<Mood, Shade>> = Mood.entries.flatMap { m -> Shade.entries.map { m to it } }
}
