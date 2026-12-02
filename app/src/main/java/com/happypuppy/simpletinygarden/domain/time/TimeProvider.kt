package com.happypuppy.simpletinygarden.domain.time

/**
 * Injectable epoch-millisecond clock abstraction for deterministic growth calculations and testing.
 */
fun interface TimeProvider {
    fun nowEpochMs(): Long
}
