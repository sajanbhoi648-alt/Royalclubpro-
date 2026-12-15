package com.example.ui.screens.play

import com.example.domain.model.GameModeDirectory
import com.example.domain.model.GameModeInfo

/**
 * Pure matka generation and validation utilities for all 18 Game Modes.
 */
object BidCalculators {

    private val matkaOrder = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 0)

    fun formatMatkaPanna(d1: Int, d2: Int, d3: Int): String {
        val sorted = listOf(d1, d2, d3).sortedBy { if (it == 0) 10 else it }
        return sorted.joinToString("")
    }

    /** Any 3-digit panna in matka order (0 last): "801" -> "180". */
    fun canonicalPanna(raw: String): String {
        val digits = raw.filter(Char::isDigit)
        if (digits.length != 3) return digits
        return digits.map { it.digitToInt() }
            .sortedBy { if (it == 0) 10 else it }
            .joinToString("")
    }

    fun isSinglePanna(raw: String): Boolean {
        if (raw.length != 3 || raw.any { !it.isDigit() }) return false
        return raw.toSet().size == 3
    }

    fun isDoublePanna(raw: String): Boolean {
        if (raw.length != 3 || raw.any { !it.isDigit() }) return false
        return raw.toSet().size == 2
    }

    fun isTriplePanna(raw: String): Boolean {
        if (raw.length != 3 || raw.any { !it.isDigit() }) return false
        return raw.toSet().size == 1
    }

    fun allSinglePannas(): List<String> {
        val out = mutableListOf<String>()
        for (i in matkaOrder.indices) {
            for (j in i + 1 until matkaOrder.size) {
                for (k in j + 1 until matkaOrder.size) {
                    out += "${matkaOrder[i]}${matkaOrder[j]}${matkaOrder[k]}"
                }
            }
        }
        return out
    }

    fun allDoublePannas(): List<String> {
        val out = mutableSetOf<String>()
        for (i in matkaOrder.indices) {
            for (j in i + 1 until matkaOrder.size) {
                val a = matkaOrder[i]
                val b = matkaOrder[j]
                out += formatMatkaPanna(a, a, b)
                out += formatMatkaPanna(a, b, b)
            }
        }
        return out.toList()
    }

    fun singlePannasForAnk(ank: Int): List<String> {
        val target = ank.mod(10)
        return allSinglePannas().filter { p ->
            p.sumOf { it.digitToInt() }.mod(10) == target
        }
    }

    fun doublePannasForAnk(ank: Int): List<String> {
        val target = ank.mod(10)
        return allDoublePannas().filter { p ->
            p.sumOf { it.digitToInt() }.mod(10) == target
        }
    }

    fun spMotorPannas(digitsRaw: String): List<String> {
        val pool = digitsRaw.filter(Char::isDigit).map { it.digitToInt() }.distinct()
            .sortedBy { if (it == 0) 10 else it }
        if (pool.size < 3) return emptyList()
        val out = mutableListOf<String>()
        for (i in pool.indices) {
            for (j in i + 1 until pool.size) {
                for (k in j + 1 until pool.size) {
                    out += "${pool[i]}${pool[j]}${pool[k]}"
                }
            }
        }
        return out
    }

    fun dpMotorPannas(digitsRaw: String): List<String> {
        val pool = digitsRaw.filter(Char::isDigit).map { it.digitToInt() }.distinct()
            .sortedBy { if (it == 0) 10 else it }
        if (pool.size < 2) return emptyList()
        val out = mutableSetOf<String>()
        for (i in pool.indices) {
            for (j in i + 1 until pool.size) {
                val a = pool[i]
                val b = pool[j]
                out += formatMatkaPanna(a, a, b)
                out += formatMatkaPanna(a, b, b)
            }
        }
        return out.toList()
    }

    fun pannaFamily(rootRaw: String): List<String> {
        if (rootRaw.length != 3 || rootRaw.any { !it.isDigit() }) return emptyList()
        val d1 = rootRaw[0].digitToInt()
        val d2 = rootRaw[1].digitToInt()
        val d3 = rootRaw[2].digitToInt()
        val c1 = listOf(d1, (d1 + 5) % 10)
        val c2 = listOf(d2, (d2 + 5) % 10)
        val c3 = listOf(d3, (d3 + 5) % 10)
        val out = linkedSetOf<String>()
        for (a in c1) {
            for (b in c2) {
                for (c in c3) {
                    out += formatMatkaPanna(a, b, c)
                }
            }
        }
        return out.toList()
    }

    fun cyclePatti(anchorRaw: String): List<String> {
        if (anchorRaw.length != 2 || anchorRaw.any { !it.isDigit() }) return emptyList()
        val a = anchorRaw[0].digitToInt()
        val b = anchorRaw[1].digitToInt()
        return (0..9).map { third ->
            formatMatkaPanna(a, b, third)
        }.distinct()
    }

    fun jodiFamily(baseRaw: String): List<String> {
        if (baseRaw.length != 2 || baseRaw.any { !it.isDigit() }) return emptyList()
        val a = baseRaw[0].digitToInt()
        val b = baseRaw[1].digitToInt()
        val ca = (a + 5) % 10
        val cb = (b + 5) % 10
        val out = linkedSetOf<String>()
        val pairs = listOf(
            a to b, a to cb, ca to b, ca to cb,
            b to a, b to ca, cb to a, cb to ca
        )
        pairs.forEach { (x, y) -> out += "$x$y" }
        return out.toList()
    }

    fun isFullCycleOnly(mode: GameModeInfo): Boolean {
        return mode.index in setOf(2, 3, 12, 15, 16, 17)
    }

    /** Modes that need the open bidding window: they stop once open bids close. */
    fun needsOpenWindow(modeIndex: Int): Boolean {
        return modeIndex in setOf(2, 3, 12, 15, 17)
    }

    fun allHundredJodis(): List<String> = (0..99).map { it.toString().padStart(2, '0') }

    fun allTriplePannas(): List<String> = (0..9).map { "$it$it$it" }

    val quickAmounts = listOf(10, 20, 50, 100, 500)

    val redJodiSet = GameModeDirectory.RED_JODIS.toSet()
}
