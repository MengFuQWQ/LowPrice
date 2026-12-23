package com.lowprice.app.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A tiny in-process mailbox between MainActivity (which receives ACTION_SEND) and
 * the Add screen. It is deliberately not persisted: the form remains editable and
 * the original intent is replayed if the process is recreated.
 */
object ShareInbox {

    private val _draft = MutableStateFlow<SharedProductDraft?>(null)
    val draft: StateFlow<SharedProductDraft?> = _draft.asStateFlow()

    fun publish(text: String?, extraTitle: String? = null) {
        ShareParser.parse(text, extraTitle)?.let { _draft.value = it }
    }

    fun consume() {
        _draft.value = null
    }
}
