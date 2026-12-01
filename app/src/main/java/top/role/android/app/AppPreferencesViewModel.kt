package top.role.android.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import top.role.android.core.preferences.AppAppearance
import top.role.android.core.preferences.AppPreferencesRepository
import top.role.android.core.preferences.CURRENT_AUTH_AGREEMENT_VERSION
import top.role.android.core.preferences.DocReadingPreset
import top.role.android.core.preferences.WeekStart

class AppPreferencesViewModel(
    private val repository: AppPreferencesRepository,
) : ViewModel() {

    // ------------------------------------------------
    // Appearance
    // ------------------------------------------------

    val appearance: StateFlow<AppAppearance> =
        repository.appearance.stateIn(
            scope = viewModelScope,

            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = 5_000,
            ),

            initialValue = AppAppearance.System,
        )

    fun setAppearance(
        appearance: AppAppearance,
    ) {

        viewModelScope.launch {

            repository.setAppearance(
                appearance = appearance,
            )
        }
    }

    // ------------------------------------------------
    // Week Start
    // ------------------------------------------------

    val weekStart: StateFlow<WeekStart> =
        repository.weekStart.stateIn(
            scope = viewModelScope,

            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = 5_000,
            ),

            initialValue = WeekStart.Monday,
        )

    fun setWeekStart(
        weekStart: WeekStart,
    ) {

        viewModelScope.launch {

            repository.setWeekStart(
                weekStart = weekStart,
            )
        }
    }

    // ------------------------------------------------
    // Doc Reading Preset
    // ------------------------------------------------

    val docReadingPreset: StateFlow<DocReadingPreset> =
        repository.docReadingPreset.stateIn(
            scope = viewModelScope,

            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = 5_000,
            ),

            initialValue = DocReadingPreset.Standard,
        )

    fun setDocReadingPreset(
        preset: DocReadingPreset,
    ) {

        viewModelScope.launch {

            repository.setDocReadingPreset(
                preset = preset,
            )
        }
    }

    // ------------------------------------------------
    // Auth Agreement
    // ------------------------------------------------

    val hasAcceptedAuthAgreement: StateFlow<Boolean> =
        repository.acceptedAuthAgreementVersion
            .map { version ->

                version >= CURRENT_AUTH_AGREEMENT_VERSION
            }
            .stateIn(
                scope = viewModelScope,

                started = SharingStarted.WhileSubscribed(
                    stopTimeoutMillis = 5_000,
                ),

                initialValue = false,
            )

    fun acceptAuthAgreement() {

        viewModelScope.launch {

            repository.acceptAuthAgreement()
        }
    }

    // ------------------------------------------------
    // Factory
    // ------------------------------------------------

    companion object {

        fun factory(
            repository: AppPreferencesRepository,
        ): ViewModelProvider.Factory {

            return object : ViewModelProvider.Factory {

                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(
                    modelClass: Class<T>,
                ): T {

                    if (
                        modelClass.isAssignableFrom(
                            AppPreferencesViewModel::class.java
                        )
                    ) {

                        return AppPreferencesViewModel(
                            repository = repository,
                        ) as T
                    }

                    throw IllegalArgumentException(
                        "Unknown ViewModel class: ${modelClass.name}"
                    )
                }
            }
        }
    }
}