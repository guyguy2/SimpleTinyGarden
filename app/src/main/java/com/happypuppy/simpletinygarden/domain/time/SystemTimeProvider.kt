package com.happypuppy.simpletinygarden.domain.time

/**
 * Production [TimeProvider] backed by [System.currentTimeMillis].
 */
class SystemTimeProvider : TimeProvider {
    override fun nowEpochMs(): Long = System.currentTimeMillis()
}
