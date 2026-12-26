package app.bloomling.data

import android.content.Context
import app.bloomling.domain.Engine
import app.bloomling.domain.Mark
import app.bloomling.domain.Reaction
import app.bloomling.domain.Settings
import app.bloomling.domain.Treat
import app.bloomling.domain.World
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

/**
 * The whole garden is one small JSON document (garden.json), written after every change.
 * A copy of the previous version is kept as garden.bak in case a write is cut short. Photos live in filesDir/photos.
 */
class Store(private val ctx: Context, private val scope: CoroutineScope) {
    private val file = File(ctx.filesDir, "garden.json")
    private val bak = File(ctx.filesDir, "garden.bak")
    private val lock = Mutex()
    private val _world = MutableStateFlow(load())
    val world: StateFlow<World> = _world

    /** Called after every change (the widget redraws). */
    var onChange: (World) -> Unit = {}

    fun now() = _world.value
    fun today(): Long = LocalDate.now().toEpochDay()

    private fun load(): World {
        for (f in listOf(file, bak)) {
            val w = runCatching { JSON.decodeFromString(World.serializer(), f.readText()) }.getOrNull()
            if (w != null) return w
        }
        return World()
    }

    fun update(change: (World) -> World) {
        val w = change(_world.value)
        if (w == _world.value) return
        _world.value = w
        scope.launch(Dispatchers.IO) { save(w) }
        onChange(w)
    }

    private suspend fun save(w: World) = lock.withLock {
        val text = JSON.encodeToString(World.serializer(), w)
        if (file.exists()) file.copyTo(bak, overwrite = true)
        val tmp = File(ctx.filesDir, "garden.tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) { file.writeText(text); tmp.delete() }
    }

    fun replace(w: World) = update { w }
    fun export(): String = JSON.encodeToString(World.serializer(), _world.value)
    fun import(text: String): Boolean {
        val w = runCatching { JSON.decodeFromString(World.serializer(), text) }.getOrNull() ?: return false
        replace(w); return true
    }

    val photos: File get() = File(ctx.filesDir, "photos").apply { mkdirs() }

    // ——— actions ———

    fun tick() = update { Engine.tick(it, today()) }
    fun settings(change: (Settings) -> Settings) = update { it.copy(settings = change(it.settings)) }

    fun mark(m: Mark): Reaction {
        var r: Reaction? = null
        // telling a day ends a rest (#5)
        update { val (w, rr) = Engine.mark(Engine.rest(it, false, today()), m, today(), late = m.day < today() && LocalTime.now().hour < Engine.LATE); r = rr; w }
        return r!!
    }

    /** Answers the question of the day; the companion's reply, or null if an old answer was only rewritten (#12). */
    fun answer(text: String, day: Long): Reaction? {
        var r: Reaction? = null
        update { val (w, rr) = Engine.answer(it, text, day, today()); r = rr; w }
        return r
    }
    fun deleteAnswer(day: Long) = update { Engine.deleteAnswer(it, day) }

    fun editMark(m: Mark) = update { Engine.tick(Engine.editMark(it, m), today()) }
    fun deleteMark(id: Long) = update { w ->
        w.marks.firstOrNull { it.id == id }?.photo?.takeIf { it.isNotBlank() }?.let { File(photos, it).delete() }
        Engine.tick(Engine.deleteMark(w, id), today())
    }

    fun first(species: String) = update { Engine.tick(Engine.first(it, species, today()), today()) }
    fun invite() = update { Engine.tick(Engine.invite(it, today()), today()) }
    fun letGo() = update { Engine.letGo(it) }
    fun companion(id: Long) = update { Engine.setCompanion(it, id) }
    fun release(id: Long) = update { Engine.release(it, id) }
    fun rename(id: Long, name: String) = update { Engine.rename(it, id, name) }
    fun buyTreat(t: Treat) = update { Engine.tick(Engine.buyTreat(it, t), today()) }
    fun buy(key: String) = update { Engine.tick(Engine.buy(it, key), today()) }

    /** Returns (favourite?, new level or -1). */
    fun feed(id: Long, t: Treat): Pair<Boolean, Int> {
        var out = false to -1
        update { val (w, fav, l) = Engine.feed(it, id, t, today()); out = fav to l; Engine.tick(w, today()) }
        return out
    }

    fun pat(id: Long): Int {
        var l = -1
        update { val (w, ll) = Engine.pat(it, id, today()); l = ll; Engine.tick(w, today()) }
        return l
    }

    fun wear(id: Long, hat: String) = update { Engine.wear(it, id, hat) }
    fun place(item: String, spot: Int?) = update { Engine.placeDecor(it, item, spot) }
    fun moveDecor(item: String, x: Float, y: Float) = update { Engine.moveDecor(it, item, x, y) }
    fun readLetter(id: Long) = update { Engine.tick(Engine.readLetter(it, id, today()), today()) }
    fun press(day: Long) = update { Engine.tick(Engine.press(it, day, today()), today()) }
    fun forget(day: Long, yes: Boolean) = update { Engine.forget(it, day, yes) }
    fun walkBack() = update { Engine.tick(Engine.walkBack(it), today()) }
    fun addOwn(t: app.bloomling.domain.OwnTag) = update { Engine.addOwn(it, t) }
    fun dropOwn(name: String) = update { Engine.dropOwn(it, name) }
    fun editOwn(old: String, t: app.bloomling.domain.OwnTag) = update { Engine.editOwn(it, old, t) }
    fun editTag(t: app.bloomling.domain.Tag, e: app.bloomling.domain.OwnTag?) = update { Engine.editTag(it, t, e) }
    fun hideTag(t: app.bloomling.domain.Tag, hide: Boolean) = update { Engine.hideTag(it, t, hide) }
    fun addFeel(f: app.bloomling.domain.OwnFeel) = update { Engine.addFeel(it, f) }
    fun dropFeel(name: String) = update { Engine.dropFeel(it, name) }
    fun rest(on: Boolean) = update { Engine.tick(Engine.rest(it, on, today()), today()) }
    fun claim(key: String) = update { Engine.tick(Engine.claim(it, key), today()) }
    fun bump(key: String) = update { Engine.tick(Engine.bump(it, key, today()), today()) }

    companion object {
        val JSON = Json { ignoreUnknownKeys = true; encodeDefaults = false }
    }
}
