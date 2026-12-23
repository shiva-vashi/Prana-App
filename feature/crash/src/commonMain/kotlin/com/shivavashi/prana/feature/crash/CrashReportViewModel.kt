package com.shivavashi.prana.feature.crash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class CrashReportIntent {
    /** The user has answered whether to send it, so don't ask again. */
    ASKED,
    DELETE,
}

/** The report of the last crash, for the question at start, the More page and the report's own page. */
class CrashReportViewModel(private val reports: CrashReports, private val dispatchers: DispatcherProvider) :
    ViewModel() {

    val report: StateFlow<CrashReport?> = reports.latest

    init {
        run(reports::load)
    }

    fun onIntent(intent: CrashReportIntent) = when (intent) {
        CrashReportIntent.ASKED -> run(reports::markAsked)
        CrashReportIntent.DELETE -> run(reports::delete)
    }

    private fun run(change: () -> Unit) {
        viewModelScope.launch(dispatchers.io) { change() }
    }
}
