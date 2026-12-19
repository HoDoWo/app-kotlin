package com.hodowo.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hodowo.data.Donation
import com.hodowo.data.DonationException
import com.hodowo.data.DonationIntent
import com.hodowo.data.DonationsService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException

/** Feedback of the donation flow; the screen chooses the translated wording. */
sealed interface DonationMessage {
    /** The build has no Stripe publishable key. */
    data object NotConfigured : DonationMessage
    data object InvalidAmount : DonationMessage
    data object Cancelled : DonationMessage
    /** The PaymentSheet reported a failure. */
    data class Failed(val detail: String?) : DonationMessage
    /** The backend refused or could not be reached. */
    data class Error(val detail: String?) : DonationMessage
}

data class DonationsUiState(
    /** Waiting for the backend to create the PaymentIntent. */
    val isPreparing: Boolean = false,
    /** Set when the PaymentSheet must open; cleared by [DonationsViewModel.onPaymentPresented]. */
    val paymentToPresent: PaymentRequest? = null,
    /** The donation just paid, for the thank-you dialog. */
    val completedDonation: DonationIntent? = null,
    val donations: List<Donation> = emptyList(),
    val isLoadingHistory: Boolean = false,
    val historyLoaded: Boolean = false,
    val historyError: String? = null,
    val message: DonationMessage? = null
)

/**
 * "Support us" (#20): asks the backend for a one-off donation PaymentIntent,
 * opens the Stripe PaymentSheet with its client secret and reloads the user's
 * donation history once paid. Donations are never marketplace orders.
 */
class DonationsViewModel(
    private val service: DonationsService,
    private val publishableKey: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(DonationsUiState())
    val uiState: StateFlow<DonationsUiState> = _uiState.asStateFlow()

    private var pendingIntent: DonationIntent? = null

    /** Starts a donation of [amountCents]; 1 € to 500 € as the backend accepts. */
    fun donate(amountCents: Int) {
        val state = _uiState.value
        if (state.isPreparing || state.paymentToPresent != null || pendingIntent != null) return
        if (amountCents < MIN_CENTS || amountCents > MAX_CENTS) {
            _uiState.value = state.copy(message = DonationMessage.InvalidAmount)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isPreparing = true, message = null)
            try {
                val intent = service.createDonation(amountCents)
                if (publishableKey.isBlank()) {
                    _uiState.value = _uiState.value.copy(message = DonationMessage.NotConfigured)
                } else {
                    pendingIntent = intent
                    _uiState.value = _uiState.value.copy(
                        paymentToPresent = PaymentRequest(intent.clientSecret, publishableKey)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: DonationException) {
                _uiState.value = _uiState.value.copy(message = DonationMessage.Error(e.message))
            } catch (e: IOException) {
                _uiState.value = _uiState.value.copy(
                    message = DonationMessage.Error(e.message ?: "Could not start the donation, check your connection")
                )
            } finally {
                _uiState.value = _uiState.value.copy(isPreparing = false)
            }
        }
    }

    /** The screen opened the PaymentSheet: do not open it again on recomposition. */
    fun onPaymentPresented() {
        _uiState.value = _uiState.value.copy(paymentToPresent = null)
    }

    fun onPaymentResult(outcome: PaymentOutcome) {
        val intent = pendingIntent
        pendingIntent = null
        _uiState.value = _uiState.value.copy(paymentToPresent = null)
        when (outcome) {
            PaymentOutcome.Completed -> {
                _uiState.value = _uiState.value.copy(completedDonation = intent)
                loadHistory(force = true)
            }
            PaymentOutcome.Canceled ->
                _uiState.value = _uiState.value.copy(message = DonationMessage.Cancelled)
            is PaymentOutcome.Failed ->
                _uiState.value = _uiState.value.copy(message = DonationMessage.Failed(outcome.message))
        }
    }

    fun dismissThankYou() {
        _uiState.value = _uiState.value.copy(completedDonation = null)
    }

    fun consumeMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    /** Loads the user's donations; a paid donation forces a reload. */
    fun loadHistory(force: Boolean = false) {
        val state = _uiState.value
        if (state.isLoadingHistory || (state.historyLoaded && !force)) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingHistory = true, historyError = null)
            try {
                val donations = service.listDonations()
                _uiState.value = _uiState.value.copy(
                    donations = donations,
                    isLoadingHistory = false,
                    historyLoaded = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                _uiState.value = _uiState.value.copy(
                    isLoadingHistory = false,
                    historyError = e.message ?: "Could not load your donations"
                )
            }
        }
    }

    companion object {
        const val MIN_CENTS = 100
        const val MAX_CENTS = 50_000
    }
}
