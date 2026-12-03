package com.hodowo.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hodowo.data.PayoutBalance
import com.hodowo.data.PayoutMethodException
import com.hodowo.data.PayoutsService
import com.hodowo.data.ibanProblem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

data class PayoutsUiState(
    val balance: PayoutBalance = PayoutBalance(),
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    val holder: String = "",
    val iban: String = "",
    /** Why the holder is refused ("invalid"), shown under the field. */
    val holderError: String? = null,
    /** Why the IBAN is refused: "format", "country", "length" or "checksum". */
    val ibanError: String? = null,
    val isSaving: Boolean = false,
    /** The form is open: no account yet, or the seller is replacing it. */
    val editing: Boolean = false,
    val isWithdrawing: Boolean = false,
    /** One-off feedback: "saved", "withdrawn" or "failed". */
    val message: String? = null
) {
    val canWithdraw: Boolean
        get() = balance.method?.status == "verified" &&
            balance.availableCents >= balance.minWithdrawalCents && !isWithdrawing
}

/** The seller's payouts: IBAN checked like a bank would (mod-97), balance and withdrawals (test mode). */
class PayoutsViewModel(private val service: PayoutsService) : ViewModel() {

    private val _uiState = MutableStateFlow(PayoutsUiState())
    val uiState: StateFlow<PayoutsUiState> = _uiState.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadFailed = false) }
            try {
                val balance = service.balance()
                _uiState.update { it.copy(balance = balance, isLoading = false, editing = balance.method == null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                _uiState.update { it.copy(isLoading = false, loadFailed = true) }
            }
        }
    }

    fun onHolderChange(value: String) {
        _uiState.update { it.copy(holder = value.take(MAX_HOLDER), holderError = null) }
    }

    fun onIbanChange(value: String) {
        val cleaned = value.filter { it.isLetterOrDigit() || it == ' ' }.uppercase().take(MAX_IBAN)
        _uiState.update { it.copy(iban = cleaned, ibanError = null) }
    }

    fun edit() {
        _uiState.update { it.copy(editing = true, holder = it.balance.method?.holder.orEmpty(), iban = "") }
    }

    fun cancelEdit() {
        _uiState.update { it.copy(editing = it.balance.method == null, holderError = null, ibanError = null) }
    }

    /** Checks the IBAN here first (same rules as the backend), then saves it. */
    fun save() {
        val state = _uiState.value
        val holderOk = state.holder.trim().length >= 2 && state.holder.none { it.isDigit() }
        val ibanError = ibanProblem(state.iban)
        if (!holderOk || ibanError != null) {
            _uiState.update { it.copy(holderError = if (holderOk) null else INVALID, ibanError = ibanError) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val method = service.saveMethod(state.holder, state.iban)
                _uiState.update {
                    it.copy(
                        balance = it.balance.copy(method = method),
                        isSaving = false,
                        editing = false,
                        iban = "",
                        message = MESSAGE_SAVED
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: PayoutMethodException) {
                _uiState.update {
                    if (e.field == FIELD_HOLDER) it.copy(isSaving = false, holderError = e.reason)
                    else it.copy(isSaving = false, ibanError = e.reason)
                }
            } catch (e: IOException) {
                _uiState.update { it.copy(isSaving = false, message = MESSAGE_FAILED) }
            }
        }
    }

    fun removeMethod() {
        viewModelScope.launch {
            try {
                service.deleteMethod()
                _uiState.update { it.copy(balance = it.balance.copy(method = null), editing = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                _uiState.update { it.copy(message = MESSAGE_FAILED) }
            }
        }
    }

    fun withdraw() {
        if (!_uiState.value.canWithdraw) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWithdrawing = true) }
            try {
                val balance = service.withdraw()
                _uiState.update { it.copy(balance = balance, isWithdrawing = false, message = MESSAGE_WITHDRAWN) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                _uiState.update { it.copy(isWithdrawing = false, message = MESSAGE_FAILED) }
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    companion object {
        const val MESSAGE_SAVED = "saved"
        const val MESSAGE_WITHDRAWN = "withdrawn"
        const val MESSAGE_FAILED = "failed"
        private const val INVALID = "invalid"
        private const val FIELD_HOLDER = "holder"
        private const val MAX_HOLDER = 80
        private const val MAX_IBAN = 42
    }
}
