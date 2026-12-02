package com.happypuppy.simpletinygarden.data.local

import androidx.room.withTransaction

/**
 * Abstraction for executing repository mutations inside a single atomic database transaction.
 */
interface DatabaseTransactionRunner {
    suspend fun <R> runInTransaction(block: suspend () -> R): R
}

/**
 * Production [DatabaseTransactionRunner] backed by [TinyGardenDatabase.withTransaction].
 */
class RoomTransactionRunner(
    private val database: TinyGardenDatabase,
) : DatabaseTransactionRunner {
    override suspend fun <R> runInTransaction(block: suspend () -> R): R =
        database.withTransaction(block)
}
