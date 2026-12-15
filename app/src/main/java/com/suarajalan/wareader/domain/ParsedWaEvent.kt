package com.suarajalan.wareader.domain

enum class WaCallState {
    INCOMING_OR_ONGOING,
    MISSED
}

sealed interface ParsedWaEvent {
    data class ChatMessage(val message: ParsedWaMessage) : ParsedWaEvent

    data class CallAlert(
        val callerName: String,
        val callState: WaCallState,
        val isVideo: Boolean,
        val timestampMs: Long,
        val callKey: String
    ) : ParsedWaEvent
}
