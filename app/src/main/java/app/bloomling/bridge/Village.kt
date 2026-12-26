package app.bloomling.bridge

import android.annotation.SuppressLint
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import app.bloomling.App
import app.bloomling.BuildConfig
import app.bloomling.data.Store
import app.bloomling.domain.Catalog
import app.bloomling.domain.Engine
import app.bloomling.domain.Flowers
import app.bloomling.domain.Gift
import app.bloomling.domain.Lang
import app.bloomling.domain.World
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

/**
 * The bridge to Lingvale, the village where the pets of all the -ling apps live together.
 *
 * Lingvale asks through ContentResolver.call() and nobody else gets an answer: the caller must be Lingvale signed
 * with its release key (a debug or demo build also answers a Lingvale built with the same debug key).
 * Protocol v2, the same in every -ling app, plus the garden's own day fields:
 *  - "hello"    → {v}
 *  - "snapshot" → {json}: the residents, the species, the days and the last week's marks; each day also carries
 *    "mood" (JOY CALM LOVE SPARK SAD ANXIOUS ANGRY APATHY), "shade", "energy" (1..5), "tags" and "good" (true for the four bright moods) – the mood
 *    that Lingvale lays next to the other houses' days
 *  - "art"      → {bytes}: pet_<species>_<frame> (the resident's sheet), house_*, flower_*, area_*, garden_*
 *  - "backup"   (extras {fd}) → {ok, name}; "restore" (extras {fd}) → {ok, error}
 */
class VillageProvider : ContentProvider() {
    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val ctx = context ?: return null
        if (!trusted(ctx)) throw SecurityException("Only Lingvale may ask")
        Catalog.load(ctx)
        return when (method) {
            "hello" -> Bundle().apply { putInt("v", VERSION) }
            "snapshot" -> Bundle().apply { putString("json", snapshot(store(ctx).now(), LocalDate.now().toEpochDay()).toString()) }
            "art" -> art(ctx, arg)
            "backup" -> backup(ctx, extras)
            "restore" -> restore(ctx, extras)
            else -> null
        }
    }

    @Suppress("DEPRECATION")
    private fun fd(extras: Bundle?): ParcelFileDescriptor? = extras?.getParcelable("fd")

    private fun backup(ctx: Context, extras: Bundle?): Bundle {
        val fd = fd(extras) ?: return Bundle().apply { putBoolean("ok", false) }
        val ok = runCatching {
            val text = store(ctx).export()
            ParcelFileDescriptor.AutoCloseOutputStream(fd).use { it.write(text.toByteArray()) }
        }.onFailure { runCatching { fd.close() } }.isSuccess
        return Bundle().apply { putBoolean("ok", ok); putString("name", "bloomling.json") }
    }

    private fun restore(ctx: Context, extras: Bundle?): Bundle {
        val fd = fd(extras) ?: return Bundle().apply { putBoolean("ok", false); putString("error", "bad") }
        val ok = try {
            val text = ParcelFileDescriptor.AutoCloseInputStream(fd).use { it.readBytes().toString(Charsets.UTF_8) }
            isGarden(text) && store(ctx).import(text)
        } catch (e: Exception) {
            runCatching { fd.close() }; false
        }
        return Bundle().apply { putBoolean("ok", ok); if (!ok) putString("error", "bad") }
    }

    private fun trusted(ctx: Context): Boolean {
        val pkg = callingPackage ?: return false
        if (pkg != HUB && !pkg.startsWith("$HUB.")) return false
        val pm = ctx.packageManager
        if (HUB_CERTS.any { pm.hasSigningCertificate(pkg, it, PackageManager.CERT_INPUT_SHA256) }) return true
        return BuildConfig.DEBUG && pm.checkSignatures(pkg, ctx.packageName) == PackageManager.SIGNATURE_MATCH
    }

    @SuppressLint("DiscouragedApi")
    private fun id(ctx: Context, name: String) = ctx.resources.getIdentifier(name, "drawable", ctx.packageName)

    private fun art(ctx: Context, name: String?): Bundle? {
        if (name == null || !ART.matches(name)) return null
        // Lingvale names an animal's picture pet_<species>_<frame>; here the sheets are sp_<species>_<pose>
        val own = if (name.startsWith("pet_")) "sp_" + name.removePrefix("pet_") else name
        val id = id(ctx, own)
        if (id == 0) return null
        return Bundle().apply { putByteArray("bytes", ctx.resources.openRawResource(id).use { it.readBytes() }) }
    }

    private fun store(ctx: Context): Store {
        repeat(100) {
            runCatching { return (ctx.applicationContext as App).store }
            Thread.sleep(30)
        }
        error("not ready")
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    companion object {
        const val VERSION = 2
        const val HUB = "app.lingvale"
        private val HUB_CERTS = listOf(
            hex("CEF40A1786896D829CFA53115693AC9A53FC0349EAB84BAF64EFA648592D1ABF"),
            hex("6C264B7D86407B8DD761F54A065D5EE47815209358E9A7D448737E0AE1535752"),
        )
        private val ART = Regex("""pet_[a-z0-9_]+_[0-3]|house_[a-z0-9_]+|flower_[a-z]+_\d+|area_[a-z]+|garden_[a-z]+""")
        private fun hex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

        fun isGarden(text: String): Boolean {
            val o = runCatching { JSONObject(text) }.getOrNull() ?: return false
            val known = setOf("marks", "pets", "companion", "met", "settings", "nextId")
            return o.length() == 0 || o.keys().asSequence().any { it in known }
        }

        private fun at(day: Long) = LocalDate.ofEpochDay(day).atTime(20, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        /** A colour for each gift, for its residents' names in the village. */
        private val COLORS = mapOf(
            Gift.THOUGHT to "#6A7FA8", Gift.THANKS to "#D19A3A", Gift.REST to "#8FA37E", Gift.WORRY to "#9A86B5", Gift.MEMORY to "#B07A6A",
            Gift.BODY to "#6F9A5A", Gift.PEOPLE to "#C9805E", Gift.COURAGE to "#B4573A", Gift.DREAM to "#7E7AC4", Gift.STEAM to "#C0574A",
            Gift.QUIET to "#7F9FC4", Gift.PLAY to "#E0A93B", Gift.MAKE to "#A8774A", Gift.WONDER to "#5E8A6E", Gift.KIND to "#C98A9D",
        )

        /**
         * Everything Lingvale shows of the garden: the residents (the companion first, then the closest), every species,
         * one entry per marked day with its mood, and the last week's marks as events.
         */
        fun snapshot(w: World, today: Long): JSONObject {
            val team = w.pets.sortedWith(compareByDescending<app.bloomling.domain.Pet> { it.id == w.companion }.thenByDescending { it.trust }).take(3).map { it.id }
            val pets = JSONArray()
            for (p in w.pets) {
                val lvl = Engine.level(p.trust)
                val next = Engine.LEVELS.getOrNull(lvl + 1)
                pets.put(JSONObject()
                    .put("id", p.id).put("species", p.species).put("name", p.name)
                    .put("stage", lvl + 1)
                    .put("progress", if (next == null) 1.0 else (p.trust - Engine.LEVELS[lvl]).toDouble() / (next - Engine.LEVELS[lvl]))
                    .put("slot", team.indexOf(p.id)).put("shiny", (Catalog.sp(p.species)?.rarity ?: 0) >= 2)
                    .put("frame", 0)
                    .put("found", at(p.came)).put("hatched", at(p.came)))
            }
            val species = JSONArray()
            for (s in Catalog.species) species.put(JSONObject().put("id", s.key).put("ru", s.ru).put("en", s.en).put("color", COLORS[s.gift] ?: "#8FA37E")
                .put("aboutRu", s.aboutRu).put("aboutEn", s.aboutEn).put("rare", s.rarity >= 2))
            val days = JSONArray()
            for ((d, ms) in w.marks.groupBy { it.day }.toSortedMap()) {
                if (d <= today - 400) continue
                val last = app.bloomling.domain.dayMark(ms) ?: ms.last()   // the day's flower (#3)
                days.put(JSONObject().put("d", d).put("n", ms.size).put("min", 0)
                    .put("mood", last.mood.name).put("shade", last.shade.name).put("energy", ms.map { it.energy }.average())
                    .put("good", last.mood.good).put("tags", JSONArray(ms.flatMap { it.tags }.distinct().map { it.name })))
            }
            val events = JSONArray()
            for (m in w.marks.filter { it.day > today - 8 }) {
                val name = Flowers.names(m.mood, m.shade)
                events.put(JSONObject().put("at", m.at).put("min", 0)
                    .put("ru", "${m.mood.ru}, ${m.shade.ru} – ${name.first}").put("en", "${m.mood.en}, ${m.shade.en} – ${name.second}"))
            }
            return JSONObject()
                .put("v", VERSION).put("app", "bloomling").put("version", BuildConfig.VERSION_NAME)
                .put("ru", Lang.ru).put("scene", "garden_${app.bloomling.domain.Season.of(today).key}")
                .put("pets", pets).put("species", species).put("days", days).put("events", events)
        }

    }
}
