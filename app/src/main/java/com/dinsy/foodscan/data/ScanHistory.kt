package com.dinsy.foodscan.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dinsy.foodscan.data.local.ScanCodec
import com.dinsy.foodscan.data.local.ScanDatabase
import com.dinsy.foodscan.domain.ScanResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object ScanHistory {
    val items = mutableStateListOf<ScanResult>()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var database: ScanDatabase? = null

    fun init(context: Context) {
        if (database != null) return
        val db = ScanDatabase.get(context)
        database = db
        scope.launch {
            val stored = withContext(Dispatchers.IO) { db.loadAll() }
            items.clear()
            items.addAll(stored.map(ScanCodec::toScanResult))
        }
    }

    fun add(result: ScanResult) {
        items.add(0, result)
        val db = database ?: return
        scope.launch(Dispatchers.IO) { db.insert(ScanCodec.toEntity(result)) }
    }

    fun clear() {
        items.clear()
        val db = database ?: return
        scope.launch(Dispatchers.IO) { db.clear() }
    }
}

class AllergyProfile(context: Context) {
    private val prefs = context.getSharedPreferences("allergy_profile", Context.MODE_PRIVATE)

    var selected by mutableStateOf(prefs.getStringSet(KEY, emptySet())?.toSet() ?: emptySet())
        private set

    fun toggle(allergenId: String) {
        selected = if (allergenId in selected) selected - allergenId else selected + allergenId
        prefs.edit().putStringSet(KEY, selected).apply()
    }

    private companion object {
        const val KEY = "allergens"
    }
}
