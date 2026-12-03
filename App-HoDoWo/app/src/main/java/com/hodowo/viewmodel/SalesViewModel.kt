package com.hodowo.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hodowo.data.Order
import com.hodowo.data.SalesService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

/** The label of one sale: the PNG shown in the app and, when shared, the PDF. */
data class LabelState(
    val orderId: String,
    val png: ByteArray? = null,
    val isLoading: Boolean = true,
    val failed: Boolean = false
) {
    override fun equals(other: Any?): Boolean =
        other is LabelState && other.orderId == orderId && other.isLoading == isLoading && other.failed == failed &&
            (other.png?.contentEquals(png) ?: (png == null))

    override fun hashCode(): Int = orderId.hashCode() * 31 + (png?.contentHashCode() ?: 0)
}

data class SalesUiState(
    val sales: List<Order> = emptyList(),
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    /** Sale being updated (drop-off, handed over), so its buttons wait. */
    val updatingId: String? = null,
    val label: LabelState? = null,
    /** A PDF ready to share; the screen consumes it. */
    val pdfToShare: Pair<String, ByteArray>? = null,
    /** One-off error key: "action" or "label". */
    val message: String? = null
)

/** "My sales": the seller's sold listings, with the test label and the drop-off (Vinted-like). */
class SalesViewModel(private val service: SalesService) : ViewModel() {

    private val _uiState = MutableStateFlow(SalesUiState())
    val uiState: StateFlow<SalesUiState> = _uiState.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadFailed = false) }
            try {
                val sales = service.listSales()
                _uiState.update { it.copy(sales = sales, isLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                _uiState.update { it.copy(isLoading = false, loadFailed = true) }
            }
        }
    }

    fun markShipped(orderId: String) = update(orderId) { service.markShipped(orderId) }

    fun markHandedOver(orderId: String) = update(orderId) { service.markHandedOver(orderId) }

    fun showLabel(orderId: String) {
        _uiState.update { it.copy(label = LabelState(orderId)) }
        viewModelScope.launch {
            val png = try {
                service.label(orderId, pdf = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                null
            }
            _uiState.update { state ->
                if (state.label?.orderId != orderId) return@update state
                state.copy(label = LabelState(orderId, png = png, isLoading = false, failed = png == null))
            }
        }
    }

    fun closeLabel() {
        _uiState.update { it.copy(label = null) }
    }

    fun sharePdf(orderId: String) {
        viewModelScope.launch {
            try {
                val pdf = service.label(orderId, pdf = true)
                _uiState.update { it.copy(pdfToShare = orderId to pdf) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                _uiState.update { it.copy(message = MESSAGE_LABEL) }
            }
        }
    }

    fun consumePdf() {
        _uiState.update { it.copy(pdfToShare = null) }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun update(orderId: String, action: suspend () -> Order) {
        if (_uiState.value.updatingId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(updatingId = orderId) }
            try {
                val updated = action()
                _uiState.update { state ->
                    state.copy(
                        sales = state.sales.map { if (it.orderId == orderId) updated else it },
                        updatingId = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                _uiState.update { it.copy(updatingId = null, message = MESSAGE_ACTION) }
            }
        }
    }

    companion object {
        const val MESSAGE_ACTION = "action"
        const val MESSAGE_LABEL = "label"
    }
}
