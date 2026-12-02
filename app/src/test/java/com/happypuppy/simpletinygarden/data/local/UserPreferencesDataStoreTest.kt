package com.happypuppy.simpletinygarden.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.happypuppy.simpletinygarden.data.repository.PreferencesRepositoryImpl
import com.happypuppy.simpletinygarden.domain.model.ThemeMode
import com.happypuppy.simpletinygarden.domain.model.UserPreferences
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Unit tests for [UserPreferencesDataStore] and [PreferencesRepositoryImpl] using a real
 * file-backed DataStore on JVM.
 */
class UserPreferencesDataStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scopes = mutableListOf<Job>()

    @After
    fun cancelScopes() = runBlocking {
        scopes.forEach { it.cancelAndJoin() }
    }

    private fun preferencesFile(): File =
        File(tmp.root, "datastore/$USER_PREFERENCES_DATASTORE_NAME.preferences_pb")

    private fun openStore(file: File = preferencesFile()): Pair<DataStore<Preferences>, Job> {
        val job = Job()
        val store = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO + job),
            produceFile = { file },
        )
        scopes += job
        return store to job
    }

    private fun failingStore(error: Throwable): DataStore<Preferences> = object : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw error }
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            throw error
    }

    @Test
    fun emptyStore_emitsExpectedDefaults() = runBlocking {
        val (store, _) = openStore()
        val repo = PreferencesRepositoryImpl(UserPreferencesDataStore(store))

        assertEquals(ThemeMode.SYSTEM, repo.themeMode.first())
        assertTrue(repo.soundEnabled.first())
        assertTrue(repo.hapticsEnabled.first())
        assertEquals(
            UserPreferences(
                themeMode = ThemeMode.SYSTEM,
                soundEnabled = true,
                hapticsEnabled = true,
            ),
            repo.userPreferences.first(),
        )
    }

    @Test
    fun preferences_roundTripAndSurviveReopenOnSameFile() = runBlocking {
        val (firstStore, firstJob) = openStore()
        val firstRepo = PreferencesRepositoryImpl(UserPreferencesDataStore(firstStore))

        firstRepo.setThemeMode(ThemeMode.DARK)
        firstRepo.setSoundEnabled(false)
        firstRepo.setHapticsEnabled(false)

        assertEquals(ThemeMode.DARK, firstRepo.themeMode.first())
        assertFalse(firstRepo.soundEnabled.first())
        assertFalse(firstRepo.hapticsEnabled.first())
        firstJob.cancelAndJoin()

        assertTrue(preferencesFile().isFile)

        val (reopenedStore, _) = openStore()
        val reopenedRepo = PreferencesRepositoryImpl(UserPreferencesDataStore(reopenedStore))

        assertEquals(
            UserPreferences(
                themeMode = ThemeMode.DARK,
                soundEnabled = false,
                hapticsEnabled = false,
            ),
            reopenedRepo.userPreferences.first(),
        )
    }

    @Test
    fun unknownStoredThemeMode_fallsBackToSystem() = runBlocking {
        val (store, _) = openStore()
        store.edit { prefs ->
            prefs[stringPreferencesKey("theme_mode")] = "DEPRECATED_SEPIA"
        }

        val repo = PreferencesRepositoryImpl(UserPreferencesDataStore(store))
        assertEquals(ThemeMode.SYSTEM, repo.themeMode.first())
    }

    @Test
    fun ioExceptionOnRead_fallsBackToDefaults() = runBlocking {
        val repo = PreferencesRepositoryImpl(
            UserPreferencesDataStore(failingStore(IOException("disk unreadable"))),
        )

        assertEquals(UserPreferences(), repo.userPreferences.first())
    }

    @Test
    fun nonIoExceptionOnRead_isPropagated() = runBlocking {
        val repo = PreferencesRepositoryImpl(
            UserPreferencesDataStore(failingStore(IllegalStateException("unexpected failure"))),
        )

        try {
            repo.userPreferences.first()
            fail("Expected IllegalStateException to propagate")
        } catch (expected: IllegalStateException) {
            assertEquals("unexpected failure", expected.message)
        }
    }

    @Test
    fun datastoreFileNameAndKeys_matchContract() {
        assertEquals("tiny_garden_preferences", USER_PREFERENCES_DATASTORE_NAME)
        assertEquals("theme_mode", UserPreferencesDataStore.THEME_MODE_KEY.name)
        assertEquals("sound_enabled", UserPreferencesDataStore.SOUND_ENABLED_KEY.name)
        assertEquals("haptics_enabled", UserPreferencesDataStore.HAPTICS_ENABLED_KEY.name)
    }
}
