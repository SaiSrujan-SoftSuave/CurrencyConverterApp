package dev.example.currencyconverter.learn.flows

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The same counter exposed three different ways so the differences are visible side by side.
 *
 *  | Type          | Holds a value? | Multiple collectors? | Lifecycle aware by itself? | Best for            |
 *  |---------------|----------------|----------------------|----------------------------|---------------------|
 *  | LiveData      | yes (last)     | yes                  | YES (observe(owner))       | legacy / View + XML |
 *  | StateFlow     | yes (last)     | yes                  | no — needs repeatOnLifecycle| observable UI state |
 *  | SharedFlow    | no (by default)| yes                  | no                         | one-shot events     |
 */
class LiveDataFlowViewModel : ViewModel() {

    // ---- 1. LiveData : the classic, holds the latest value -----------------
    private val _liveCounter = MutableLiveData(0)
    val liveCounter: LiveData<Int> = _liveCounter

    // ---- 2. StateFlow : the modern state holder, always has a value --------
    private val _stateCounter = MutableStateFlow(0)
    val stateCounter: StateFlow<Int> = _stateCounter.asStateFlow()

    // ---- 3. SharedFlow : a hot event stream, NO stored value ---------------
    // replay = 0 means a collector that subscribes late will NOT see past events.
    private val _events = MutableSharedFlow<String>(replay = 0)
    val events: SharedFlow<String> = _events.asSharedFlow()

    /** Increment both counters; emit a one-shot event every 5th tick. */
    fun increment() {
        val next = (_stateCounter.value) + 1
        _stateCounter.value = next          // StateFlow: direct value assignment
        _liveCounter.value = next           // LiveData: setValue on main thread

        if (next % 5 == 0) {
            // SharedFlow: emit is suspending, so launch it in the ViewModel scope.
            viewModelScope.launch { _events.emit("Milestone reached: $next 🎉") }
        }
    }

    fun reset() {
        _stateCounter.value = 0
        _liveCounter.value = 0
        viewModelScope.launch { _events.emit("Counters reset") }
    }
}
