package com.example.util

import android.content.Context
import com.example.data.model.TransactionEntity
import com.example.data.repository.AppRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class IncomingMessageQueueItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val parsedResult: ParsedSmsResult,
    val originalAmount: Double,
    val originalCurrency: String,
    val exchangeRateUsed: Double,
    val convertedAmountYer: Double,
    val exchangeNote: String,
    val receivedTime: Long = System.currentTimeMillis()
)

object IncomingSmsManager {
    private val _messageQueue = MutableStateFlow<List<IncomingMessageQueueItem>>(emptyList())
    val messageQueue: StateFlow<List<IncomingMessageQueueItem>> = _messageQueue.asStateFlow()

    private val _currentActiveMessage = MutableStateFlow<IncomingMessageQueueItem?>(null)
    val currentActiveMessage: StateFlow<IncomingMessageQueueItem?> = _currentActiveMessage.asStateFlow()

    fun enqueueMessage(
        parsed: ParsedSmsResult,
        sarRate: Double = 430.0,
        usdRate: Double = 1620.0
    ) {
        val rateUsed = when (parsed.currency) {
            "SAR" -> sarRate
            "USD" -> usdRate
            else -> 1.0
        }
        val converted = parsed.amount * rateUsed
        val note = when (parsed.currency) {
            "SAR" -> "مصارفة آلية: ${parsed.amount} ر.س × $rateUsed = ${SmsParser.formatNumber(converted)} ر.ي"
            "USD" -> "مصارفة آلية: ${parsed.amount} $ × $rateUsed = ${SmsParser.formatNumber(converted)} ر.ي"
            else -> ""
        }

        val item = IncomingMessageQueueItem(
            parsedResult = parsed,
            originalAmount = parsed.amount,
            originalCurrency = parsed.currency,
            exchangeRateUsed = rateUsed,
            convertedAmountYer = converted,
            exchangeNote = note
        )

        val currentList = _messageQueue.value.toMutableList()
        currentList.add(item)
        _messageQueue.value = currentList

        if (_currentActiveMessage.value == null) {
            _currentActiveMessage.value = item
        }
    }

    fun dismissCurrentMessage() {
        val current = _currentActiveMessage.value ?: return
        val currentList = _messageQueue.value.toMutableList()
        currentList.removeAll { it.id == current.id }
        _messageQueue.value = currentList
        _currentActiveMessage.value = currentList.firstOrNull()
    }

    fun selectMessage(item: IncomingMessageQueueItem) {
        _currentActiveMessage.value = item
    }
}
