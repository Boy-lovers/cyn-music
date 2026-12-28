package com.cyn.music.media

import com.cyn.music.model.RepeatMode

/** Logika antrean murni agar bisa diuji tanpa Android. */
object QueueLogic {
    /** Mengembalikan indeks berikutnya, atau null bila antrean habis. */
    fun next(index: Int, size: Int, repeat: RepeatMode, ended: Boolean): Int? = when {
        size == 0 -> null
        ended && repeat == RepeatMode.Satu -> index
        index + 1 < size -> index + 1
        repeat != RepeatMode.Mati || !ended -> 0
        else -> null
    }

    fun <T> move(list: List<T>, from: Int, to: Int): List<T> {
        if (from !in list.indices || to !in list.indices) return list
        return list.toMutableList().apply { add(to, removeAt(from)) }
    }
}
