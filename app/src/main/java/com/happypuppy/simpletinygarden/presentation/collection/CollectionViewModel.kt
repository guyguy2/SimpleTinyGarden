package com.happypuppy.simpletinygarden.presentation.collection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantStat
import com.happypuppy.simpletinygarden.domain.repository.GardenRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel aggregating plant discovery counts and per-plant harvest totals
 * reactively from [GardenRepository.observePlantStats].
 */
class CollectionViewModel(
    private val gardenRepository: GardenRepository,
) : ViewModel() {

    private val persistedStats = MutableStateFlow<List<PlantStat>?>(null)

    val uiState: StateFlow<CollectionUiState> = persistedStats
        .map { stats ->
            if (stats == null) {
                CollectionUiState(isLoaded = false)
            } else {
                buildUiState(stats = stats, isLoaded = true)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = CollectionUiState(isLoaded = false),
        )

    init {
        viewModelScope.launch {
            gardenRepository.ensureInitialized()
            gardenRepository.observePlantStats().collect { stats ->
                persistedStats.value = stats
            }
        }
    }

    private fun buildUiState(
        stats: List<PlantStat>,
        isLoaded: Boolean,
    ): CollectionUiState {
        val statsByType = stats.associateBy { it.plantType }
        val entries = PlantCatalog.plants.map { config ->
            val stat = statsByType[config.type]
            CollectionPlantItemUi(
                plantType = config.type,
                discovered = stat?.discovered == true,
                harvestCount = stat?.harvestCount ?: 0,
                growthDurationMs = config.growthDurationMs,
                harvestReward = config.harvestReward,
            )
        }
        val totalPlants = PlantCatalog.plants.size
        val discoveredCount = entries.count { it.discovered }
        val totalHarvests = entries.sumOf { it.harvestCount }
        val completionProgress = if (totalPlants > 0) {
            (discoveredCount.toFloat() / totalPlants.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        return CollectionUiState(
            isLoaded = isLoaded,
            discoveredCount = discoveredCount,
            totalPlants = totalPlants,
            totalHarvests = totalHarvests,
            completionProgress = completionProgress,
            entries = entries,
        )
    }
}
