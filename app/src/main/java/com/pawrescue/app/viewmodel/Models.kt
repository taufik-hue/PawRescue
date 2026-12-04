package com.pawrescue.app.viewmodel

import androidx.lifecycle.*
import com.pawrescue.app.data.model.*
import com.pawrescue.app.data.repository.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface Load<out T> {
    data object Loading : Load<Nothing>

    data class Data<T>(val value: T) : Load<T>

    data class Failure(val error: Throwable) : Load<Nothing>
}

class SessionViewModel : ViewModel() {
    var profile: UserProfile? = null
        private set

    val repository = RescueRepository()
    private val generation = MutableStateFlow(0)

    fun session(value: UserProfile?) {
        profile = value
        refresh()
    }

    fun refresh() {
        generation.value++
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun <T> stream(source: () -> Flow<List<T>>) =
        generation
            .flatMapLatest {
                if (profile == null) flowOf<Load<List<T>>>(Load.Loading)
                else
                    flow<Load<List<T>>> {
                            emit(Load.Loading)
                            source().collect { emit(Load.Data(it)) }
                        }
                        .catch { emit(Load.Failure(it)) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0, 0), Load.Loading)

    val reports = stream(repository::reports)
    val pets = stream(repository::availablePets)
}

sealed interface Action {
    data object Idle : Action

    data object Busy : Action

    data class Success(val message: Int = 0) : Action

    data class Failed(val error: Throwable) : Action
}

class ActionViewModel(val saved: SavedStateHandle) : ViewModel() {
    val state = MutableStateFlow<Action>(Action.Idle)

    fun run(message: Int = 0, block: suspend () -> Unit) {
        if (state.value == Action.Busy) return
        state.value = Action.Busy
        viewModelScope.launch {
            try {
                block()
                state.value = Action.Success(message)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.value = Action.Failed(e)
            }
        }
    }

    fun consume() {
        state.value = Action.Idle
    }
}
