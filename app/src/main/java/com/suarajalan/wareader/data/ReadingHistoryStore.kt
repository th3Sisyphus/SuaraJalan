package com.suarajalan.wareader.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

enum class MessageOutcome {
    SPOKEN,
    SPOKEN_URGENT,
    CALL_ALERT,
    SKIPPED
}

data class MessageEventLog(
    val id: String = UUID.randomUUID().toString(),
    val senderName: String,
    val groupName: String?,
    val previewText: String,
    val outcome: MessageOutcome,
    val reason: String,
    val autoReplied: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

class ReadingHistoryStore(private val maxItems: Int = 50) {
    private val _events = MutableStateFlow<List<MessageEventLog>>(emptyList())
    val events: StateFlow<List<MessageEventLog>> = _events.asStateFlow()

    fun record(event: MessageEventLog) {
        _events.update { current ->
            (listOf(event) + current).take(maxItems)
        }
    }

    fun clear() {
        _events.value = emptyList()
    }
}
