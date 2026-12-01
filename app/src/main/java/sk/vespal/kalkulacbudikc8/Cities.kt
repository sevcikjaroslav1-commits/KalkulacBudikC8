package sk.vespal.kalkulacbudikc8

import android.content.Context
import androidx.compose.runtime.mutableStateListOf

data class City(val sk: String, val en: String, val zone: String) {
    val name: String get() = if (Lang.isEn) en else sk
}

object Cities {
    val all = listOf(
        City("Londýn", "London", "Europe/London"),
        City("Dublin", "Dublin", "Europe/Dublin"),
        City("Lisabon", "Lisbon", "Europe/Lisbon"),
        City("Paríž", "Paris", "Europe/Paris"),
        City("Madrid", "Madrid", "Europe/Madrid"),
        City("Rím", "Rome", "Europe/Rome"),
        City("Berlín", "Berlin", "Europe/Berlin"),
        City("Viedeň", "Vienna", "Europe/Vienna"),
        City("Praha", "Prague", "Europe/Prague"),
        City("Bratislava", "Bratislava", "Europe/Bratislava"),
        City("Budapešť", "Budapest", "Europe/Budapest"),
        City("Varšava", "Warsaw", "Europe/Warsaw"),
        City("Atény", "Athens", "Europe/Athens"),
        City("Kyjev", "Kyiv", "Europe/Kiev"),
        City("Istanbul", "Istanbul", "Europe/Istanbul"),
        City("Moskva", "Moscow", "Europe/Moscow"),
        City("Reykjavík", "Reykjavík", "Atlantic/Reykjavik"),
        City("Káhira", "Cairo", "Africa/Cairo"),
        City("Nairobi", "Nairobi", "Africa/Nairobi"),
        City("Johannesburg", "Johannesburg", "Africa/Johannesburg"),
        City("Dubaj", "Dubai", "Asia/Dubai"),
        City("Dillí", "Delhi", "Asia/Kolkata"),
        City("Bangkok", "Bangkok", "Asia/Bangkok"),
        City("Singapur", "Singapore", "Asia/Singapore"),
        City("Hongkong", "Hong Kong", "Asia/Hong_Kong"),
        City("Peking", "Beijing", "Asia/Shanghai"),
        City("Soul", "Seoul", "Asia/Seoul"),
        City("Tokio", "Tokyo", "Asia/Tokyo"),
        City("Sydney", "Sydney", "Australia/Sydney"),
        City("Auckland", "Auckland", "Pacific/Auckland"),
        City("Honolulu", "Honolulu", "Pacific/Honolulu"),
        City("Los Angeles", "Los Angeles", "America/Los_Angeles"),
        City("Denver", "Denver", "America/Denver"),
        City("Chicago", "Chicago", "America/Chicago"),
        City("Mexiko", "Mexico City", "America/Mexico_City"),
        City("Toronto", "Toronto", "America/Toronto"),
        City("New York", "New York", "America/New_York"),
        City("São Paulo", "São Paulo", "America/Sao_Paulo"),
        City("Buenos Aires", "Buenos Aires", "America/Argentina/Buenos_Aires"),
    )

    fun byZone(zone: String): City? = all.firstOrNull { it.zone == zone }

    /** Mestá zobrazené na obrazovke Hodiny. */
    val selected = mutableStateListOf<String>()
    private var loaded = false

    fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("world_clocks", "Europe/London,America/New_York,Asia/Tokyo") ?: ""
        selected.clear()
        selected.addAll(raw.split(',').filter { it.isNotBlank() })
    }

    fun add(ctx: Context, zone: String) {
        if (zone in selected) return
        selected.add(zone)
        save(ctx)
    }

    fun remove(ctx: Context, zone: String) {
        selected.remove(zone)
        save(ctx)
    }

    private fun save(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("world_clocks", selected.joinToString(",")).apply()
    }
}
