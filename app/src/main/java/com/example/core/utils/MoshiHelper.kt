package com.example.core.utils

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.lang.reflect.ParameterizedType

/**
 * Global singleton utility that manages Moshi JSON serialization adapters for clean, non-repetitive mappings.
 */
object MoshiHelper {

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    /**
     * Maps a JSON string into a specific type.
     */
    inline fun <reified T> fromJson(json: String): T? {
        return try {
            moshi.adapter(T::class.java).fromJson(json)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Serializes a type entity into a JSON string.
     */
    inline fun <reified T> toJson(value: T): String {
        return moshi.adapter(T::class.java).toJson(value)
    }

    /**
     * Maps a JSON string representing an array into a generic typed Kotlin List.
     */
    inline fun <reified T> fromJsonList(json: String): List<T>? {
        return try {
            val type: ParameterizedType = Types.newParameterizedType(List::class.java, T::class.java)
            moshi.adapter<List<T>>(type).fromJson(json)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Serializes a List of entities into its JSON array format.
     */
    inline fun <reified T> toJsonList(value: List<T>): String {
        val type: ParameterizedType = Types.newParameterizedType(List::class.java, T::class.java)
        return moshi.adapter<List<T>>(type).toJson(value)
    }
}
