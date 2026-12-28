package com.sixeven.liftlog.data.local

import androidx.room.TypeConverter
import org.json.JSONArray

class CatalogConverters {
    @TypeConverter
    fun encodeStrings(values: List<String>): String = JSONArray(values).toString()

    @TypeConverter
    fun decodeStrings(value: String): List<String> {
        val array = JSONArray(value)
        return List(array.length()) { index -> array.getString(index) }
    }
}
