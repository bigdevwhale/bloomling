package app.bloomling.domain

/** Enamel pins for small milestones: badge_<pic>. Each brings ten drops of dew. */
data class Badge(val key: String, val pic: Int, val ru: String, val en: String, val aboutRu: String, val aboutEn: String, val ok: (World, Long) -> Boolean) {
    val title get() = tr(ru, en)
    val about get() = tr(aboutRu, aboutEn)
}

object Badges {
    private fun days(w: World) = w.marks.map { it.day }.distinct().size
    private fun notes(w: World) = w.marks.map { it.day to it.note.isNotBlank() }.filter { it.second }.map { it.first }.distinct().size
    private fun seasonMarked(w: World, s: Season) = w.marks.any { Season.of(it.day) == s }

    val all = listOf(
        Badge("first", 0, "Первый росток", "First sprout", "Первая отметка настроения.", "The first mood mark.") { w, _ -> w.marks.isNotEmpty() },
        Badge("week", 3, "Неделя в саду", "A week in the garden", "Семь дней с отметками.", "Seven days with marks.") { w, _ -> days(w) >= 7 },
        Badge("month", 1, "Месяц цветов", "A month of flowers", "Тридцать дней с отметками.", "Thirty days with marks.") { w, _ -> days(w) >= 30 },
        Badge("hundred", 23, "Сто дней", "A hundred days", "Сто дней с отметками.", "A hundred days with marks.") { w, _ -> days(w) >= 100 },
        Badge("year", 15, "Целый год", "A whole year", "Триста шестьдесят пять дней с отметками.", "365 days with marks.") { w, _ -> days(w) >= 365 },
        Badge("honest", 2, "Честно о грустном", "Honest about sadness", "Отметить и трудный день тоже.", "Mark a hard day too.") { w, _ -> w.marks.any { !it.mood.good } },
        Badge("rainbow", 11, "Вся радуга", "The whole rainbow", "Все пять настроений за одну неделю.", "All five moods in one week.") { w, _ ->
            w.marks.groupBy { monday(it.day) }.values.any { l -> l.map { it.mood }.toSet().size == 5 }
        },
        Badge("answer", 24, "Первый ответ", "The first answer", "Ответить на вопрос дня.", "Answer a question of the day.") { w, _ -> w.answers.isNotEmpty() || w.marks.any { it.note.isNotBlank() } },
        Badge("notes10", 10, "Десять страниц", "Ten pages", "Записи в дневнике за десять дней.", "Diary lines on ten days.") { w, _ -> notes(w) >= 10 },
        Badge("notes50", 20, "Толстая тетрадь", "A thick notebook", "Записи за пятьдесят дней.", "Diary lines on fifty days.") { w, _ -> notes(w) >= 50 },
        Badge("photo", 9, "Снимок дня", "Photo of the day", "Первая фотография дня.", "The first photo of a day.") { w, _ -> w.marks.any { it.photo.isNotBlank() } },
        Badge("guest", 7, "Гость у калитки", "A guest at the gate", "Первый гость.", "The first guest.") { w, _ -> w.visits.values.sum() >= 2 },
        Badge("met25", 26, "Двадцать пять знакомых", "Twenty-five met", "Встретить двадцать пять видов.", "Meet 25 species.") { w, _ -> w.met.size >= 25 },
        Badge("met100", 19, "Сто знакомых", "A hundred met", "Встретить сто видов.", "Meet 100 species.") { w, _ -> w.met.size >= 100 },
        Badge("met200", 21, "Двести знакомых", "Two hundred met", "Встретить двести видов.", "Meet 200 species.") { w, _ -> w.met.size >= 200 },
        Badge("met300", 30, "Все до одного", "Every last one", "Встретить все триста видов.", "Meet all 300 species.") { w, _ -> w.met.size >= 300 },
        Badge("friend", 5, "Ключ от сердца", "Key to a heart", "Подружиться с кем-нибудь.", "Become friends with someone.") { w, _ -> w.pets.any { Engine.level(it.trust) >= 2 } },
        Badge("house", 8, "Новоселье", "Housewarming", "Первый домик в долине.", "The first house in the valley.") { w, _ -> w.pets.any { it.house } },
        Badge("houses10", 18, "Целая улица", "A whole street", "Десять домиков в долине.", "Ten houses in the valley.") { w, _ -> w.pets.count { it.house } >= 10 },
        Badge("soul", 17, "Родная душа", "Kindred spirit", "Самое большое доверие.", "The deepest trust.") { w, _ -> w.pets.any { Engine.level(it.trust) >= 3 } },
        Badge("valley", 22, "Новые места", "New places", "Открыть третью часть долины.", "Open the third part of the valley.") { w, _ -> Engine.openAreas(w) >= 3 },
        Badge("fav", 25, "Любимый вкус", "A favourite taste", "Найти любимое лакомство.", "Find a favourite treat.") { w, _ -> w.pets.any { p -> Catalog.sp(p.species)?.treat in p.tried } },
        Badge("letter", 29, "Весточка", "A letter", "Получить весточку из хорошего дня.", "Get a letter from a good day.") { w, _ -> w.letters.isNotEmpty() },
        Badge("herbarium", 6, "Гербарий", "Herbarium", "Засушить десять цветов.", "Press ten flowers.") { w, _ -> w.pressed.size >= 10 },
        Badge("dew", 16, "Полное ведро", "A full bucket", "Собрать пятьсот капель росы.", "Collect 500 drops of dew.") { w, _ -> w.dewAll >= 500 },
        Badge("shop", 27, "Хозяйство", "Housekeeping", "Пять вещей из лавки.", "Five things from the shop.") { w, _ -> w.owned.size >= 5 },
        Badge("night", 4, "Полуночник", "Night owl", "Отметиться после одиннадцати вечера.", "Mark after eleven at night.") { w, _ ->
            w.marks.any { it.at >= Engine.at(it.day, 23 * 60) }
        },
        Badge("errands", 28, "Все поручения", "All errands", "Выполнить все три поручения недели.", "Do all three errands of a week.") { w, _ -> w.errands.size == 3 && w.errands.all { it.claimed } },
        Badge("winter", 12, "Зимний сад", "Winter garden", "Отметки зимой.", "Marks in winter.") { w, _ -> seasonMarked(w, Season.WINTER) },
        Badge("spring", 14, "Весенний сад", "Spring garden", "Отметки весной.", "Marks in spring.") { w, _ -> seasonMarked(w, Season.SPRING) },
        Badge("autumn", 13, "Осенний сад", "Autumn garden", "Отметки осенью.", "Marks in autumn.") { w, _ -> seasonMarked(w, Season.AUTUMN) },
        Badge("bloom12", 31, "Полная клумба", "A full bed", "Все двенадцать цветов одного настроения.", "All twelve flowers of one mood.") { w, _ ->
            w.marks.groupBy { it.mood }.values.any { l -> l.map { it.shade }.toSet().size == 12 }
        },
    )

    fun of(key: String) = all.firstOrNull { it.key == key }

    fun check(w: World, today: Long): World {
        var out = w
        for (b in all) if (b.key !in out.badges && b.ok(out, today)) out = out.copy(badges = out.badges + (b.key to today), dew = out.dew + 10, dewAll = out.dewAll + 10)
        return out
    }
}
