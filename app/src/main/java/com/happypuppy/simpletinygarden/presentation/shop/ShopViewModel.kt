package com.happypuppy.simpletinygarden.presentation.shop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simpletinygarden.domain.engine.GardenRules
import com.happypuppy.simpletinygarden.domain.model.GardenState
import com.happypuppy.simpletinygarden.domain.model.PlantCatalog
import com.happypuppy.simpletinygarden.domain.model.PlantType
import com.happypuppy.simpletinygarden.domain.repository.GardenRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for the Seed Shop screen, exposing all 5 plants with affordability,
 * Free Recovery Carrot state, and active seed selection synced to [GardenRepository].
 */
class ShopViewModel(
    private val gardenRepository: GardenRepository,
    private val gardenRules: GardenRules,
) : ViewModel() {

    private val persistedGardenState = MutableStateFlow<GardenState?>(null)

    private val _events = Channel<ShopEvent>(Channel.BUFFERED)
    val events: Flow<ShopEvent> = _events.receiveAsFlow()

    val uiState: StateFlow<ShopUiState> = persistedGardenState
        .map { gardenState ->
            if (gardenState == null) {
                ShopUiState(isLoaded = false)
            } else {
                buildUiState(gardenState = gardenState, isLoaded = true)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ShopUiState(isLoaded = false),
        )

    init {
        viewModelScope.launch {
            gardenRepository.ensureInitialized()
            gardenRepository.observeGardenState().collect { gardenState ->
                persistedGardenState.value = gardenState
            }
        }
    }

    /** Processes user interactions on the Seed Shop screen. */
    fun onAction(action: ShopAction) {
        when (action) {
            is ShopAction.OnSelectSeed -> handleSelectSeed(action.plantType)
            ShopAction.OnGoToGardenClick -> {
                viewModelScope.launch {
                    _events.send(ShopEvent.NavigateToGarden)
                }
            }
        }
    }

    private fun handleSelectSeed(plantType: PlantType) {
        viewModelScope.launch {
            val gardenState = persistedGardenState.value ?: run {
                gardenRepository.ensureInitialized()
                gardenRepository.observeGardenState().first()
            }
            val effectiveCost = gardenRules.effectivePlantCost(
                plantType = plantType,
                coins = gardenState.coins,
                plots = gardenState.plots,
            )
            if (gardenState.coins >= effectiveCost) {
                gardenRepository.selectSeed(plantType)
                _events.send(ShopEvent.SeedSelected(plantType))
            } else {
                _events.send(
                    ShopEvent.SeedUnaffordable(
                        plantType = plantType,
                        requiredCoins = effectiveCost,
                        availableCoins = gardenState.coins,
                        coinsShort = (effectiveCost - gardenState.coins).coerceAtLeast(0),
                    ),
                )
            }
        }
    }

    private fun buildUiState(
        gardenState: GardenState,
        isLoaded: Boolean,
    ): ShopUiState {
        val freeRecoveryActive = gardenRules.isFreeRecoveryActive(
            coins = gardenState.coins,
            plots = gardenState.plots,
        )
        val items = PlantCatalog.plants.map { config ->
            val effectiveCost = gardenRules.effectivePlantCost(
                plantType = config.type,
                coins = gardenState.coins,
                plots = gardenState.plots,
            )
            val isAffordable = gardenState.coins >= effectiveCost
            ShopSeedItemUi(
                plantType = config.type,
                baseCost = config.seedCost,
                effectiveCost = effectiveCost,
                growthDurationMs = config.growthDurationMs,
                harvestReward = config.harvestReward,
                netProfit = config.harvestReward - effectiveCost,
                isSelected = gardenState.selectedPlant == config.type,
                isAffordable = isAffordable,
                coinsShort = (effectiveCost - gardenState.coins).coerceAtLeast(0),
                isFreeRecovery = freeRecoveryActive && config.type == PlantCatalog.RECOVERY_PLANT,
            )
        }
        return ShopUiState(
            isLoaded = isLoaded,
            coins = gardenState.coins,
            selectedPlant = gardenState.selectedPlant,
            isFreeRecoveryActive = freeRecoveryActive,
            items = items,
        )
    }
}
