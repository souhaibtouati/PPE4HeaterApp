package com.touati.ppe4heaterapp.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.touati.ppe4heaterapp.data.local.entity.DailyEnergyEntity
import com.touati.ppe4heaterapp.data.local.entity.DailyWaterEntity
import com.touati.ppe4heaterapp.data.model.EnergyTotals
import com.touati.ppe4heaterapp.data.model.WaterTotals
import com.touati.ppe4heaterapp.data.repository.KospelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class StatisticsTab { ENERGY, WATER }

enum class HistoryPeriod(val days: Int, val label: String) {
    WEEK(7, "7D"),
    MONTH(30, "30D"),
    QUARTER(90, "90D")
}

data class StatisticsUiState(
    val selectedTab: StatisticsTab = StatisticsTab.ENERGY,
    val selectedPeriod: HistoryPeriod = HistoryPeriod.MONTH,
    val energyTotals: EnergyTotals? = null,
    val waterTotals: WaterTotals? = null,
    val dailyEnergyHistory: List<DailyEnergyEntity> = emptyList(),
    val dailyWaterHistory: List<DailyWaterEntity> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val repository: KospelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatisticsUiState())
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    init {
        loadStatistics()
    }

    fun selectTab(tab: StatisticsTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectPeriod(period: HistoryPeriod) {
        _uiState.update { it.copy(selectedPeriod = period) }
    }

    fun loadStatistics() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val energyResult = repository.getEnergyTotals()
                val waterResult = repository.getWaterTotals()

                val dailyEnergy = repository.getStoredDailyEnergy(90)
                val dailyWater = repository.getStoredDailyWater(90)

                _uiState.update { state ->
                    state.copy(
                        energyTotals = energyResult.getOrNull() ?: state.energyTotals,
                        waterTotals = waterResult.getOrNull() ?: state.waterTotals,
                        dailyEnergyHistory = dailyEnergy,
                        dailyWaterHistory = dailyWater,
                        isLoading = false,
                        error = if (energyResult.isFailure && waterResult.isFailure)
                            energyResult.exceptionOrNull()?.message else null
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }
}
