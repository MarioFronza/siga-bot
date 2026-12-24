package br.com.mariofronza.sigabot.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mariofronza.sigabot.api.ApiException
import br.com.mariofronza.sigabot.api.Assessment
import br.com.mariofronza.sigabot.api.Enrollment
import br.com.mariofronza.sigabot.api.SigaBotClient
import br.com.mariofronza.sigabot.api.SyncFailureReason
import br.com.mariofronza.sigabot.api.SyncRequest
import br.com.mariofronza.sigabot.api.SyncStatus
import br.com.mariofronza.sigabot.api.Term
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

data class GradesState(
    val terms: List<Term> = emptyList(),
    val selected: Term? = null,
    val enrollments: List<Enrollment> = emptyList(),
    val lastSyncedAt: Instant? = null,
    val failure: SyncFailureReason? = null,
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val message: String? = null,
    val sessionExpired: Boolean = false,
    val firstName: String = "",
    val firstAccess: Boolean = false,
    val syncingTerm: Term? = null,
    val notice: String? = null,
    val loaded: Boolean = false,
    val focused: SubjectDetail? = null,
) {
    val average: Double? get() = enrollments.mapNotNull { it.finalGrade }.takeIf { it.isNotEmpty() }?.average()
    val standings: Map<Standing, Int> get() = enrollments.groupingBy { standingOf(it.result) }.eachCount()

    val partialAverage: Double? get() = enrollments.mapNotNull { it.partialAverage }.takeIf { it.isNotEmpty() }?.average()
    val attendance: Double? get() = enrollments.mapNotNull { it.attendancePercentage }.takeIf { it.isNotEmpty() }?.average()
    val shown: Enrollment? get() = focusedEnrollment ?: enrollments.firstOrNull()

    val credentialRejected: Boolean get() = failure == SyncFailureReason.INVALID_CREDENTIAL

    fun enrollment(term: Term, subject: String, classSection: String): Enrollment? =
        enrollments.takeIf { term == selected }?.find { it.subject == subject && it.classSection == classSection }

    val focusedEnrollment: Enrollment? get() = focused?.let { enrollment(it.period, it.subject, it.classSection) }
}

class GradesViewModel(
    private val client: SigaBotClient,
    private val pollInterval: Duration = 2.seconds,
    private val opening: Term? = null,
) : ViewModel() {
    private val state = MutableStateFlow(GradesState())
    val uiState: StateFlow<GradesState> = state.asStateFlow()

    fun load(): Job = viewModelScope.launch {
        state.update { it.copy(loading = true) }
        guarded {
            val user = client.me()
            state.update { it.copy(firstName = user.fullName.substringBefore(' ')) }
        }
        guarded {
            val status = reload()
            state.update { it.copy(loading = false) }
            follow(status)
        }
        state.update { it.copy(loading = false, refreshing = false) }
    }

    fun open(): Job =
        if (state.value.let { !it.loaded || it.credentialRejected }) load()
        else viewModelScope.launch {
            guarded { follow(client.syncStatus()) }
            state.update { it.copy(refreshing = false) }
        }

    fun select(term: Term): Job = viewModelScope.launch {
        state.update { it.copy(selected = term, enrollments = emptyList(), loading = true, focused = it.focused?.takeIf { focused -> focused.period == term }) }
        guarded {
            val enrollments = client.enrollments(term)
            state.update { if (it.selected == term) it.copy(enrollments = enrollments) else it }
        }
        state.update { if (it.selected == term) it.copy(loading = false) else it }
    }

    fun focus(subject: SubjectDetail?) = state.update { it.copy(focused = subject) }

    fun refresh(everyTerm: Boolean = false): Job = viewModelScope.launch {
        val term = state.value.selected.takeUnless { everyTerm }
        state.update { it.copy(refreshing = true, syncingTerm = term, message = null) }
        guarded {
            client.requestSync(term?.let(SyncRequest::of) ?: SyncRequest.everything())
            val status = awaitSync()
            reload(status)
            if (status.finished) state.update { it.copy(notice = GRADES_UPDATED) }
        }
        state.update { it.copy(refreshing = false, syncingTerm = null) }
    }

    private suspend fun awaitSync(): SyncStatus {
        var status = client.syncStatus()
        repeat(MAX_POLLS - 1) {
            if (!status.pending && !status.running) return status
            delay(pollInterval)
            status = client.syncStatus()
        }
        return status
    }

    private suspend fun follow(status: SyncStatus) {
        if (!status.pending && !status.running) return
        state.update { it.copy(refreshing = true) }
        if (reload(awaitSync()).finished) state.update { it.copy(notice = GRADES_UPDATED) }
    }

    fun messageShown() = state.update { it.copy(message = null) }

    fun noticeShown() = state.update { it.copy(notice = null) }

    private suspend fun reload(synced: SyncStatus? = null): SyncStatus {
        val terms = client.terms().sortedWith(compareByDescending<Term> { it.year }.thenByDescending { it.term })
        val term = (state.value.selected ?: opening)?.takeIf { it in terms } ?: terms.firstOrNull()
        val enrollments = term?.let { client.enrollments(it) }.orEmpty()
        val status = synced ?: client.syncStatus()
        state.update {
            it.copy(
                terms = terms,
                loaded = true,
                firstAccess = terms.isEmpty(),
                selected = term,
                enrollments = enrollments,
                lastSyncedAt = status.lastSyncedAt,
                failure = status.lastErrorReason,
                message = status.lastErrorReason?.let(::explain),
            )
        }
        return status
    }

    private suspend fun guarded(block: suspend () -> Unit) {
        try {
            block()
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: ApiException) {
            if (failure.status == 401) state.update { it.copy(sessionExpired = true) }
            else state.update { it.copy(message = feedbackOf(failure).message) }
        } catch (_: Exception) {
            state.update { it.copy(message = CONNECTION_FAILED) }
        }
    }

    companion object {
        const val MAX_POLLS = 30
        const val GRADES_UPDATED = "Notas atualizadas"
    }
}

private val SyncStatus.finished: Boolean get() = !pending && !running && lastErrorReason == null

fun explain(reason: SyncFailureReason): String? = when (reason) {
    SyncFailureReason.INVALID_CREDENTIAL -> null
    SyncFailureReason.SIGA_UNAVAILABLE -> "O SIGA está fora do ar"
    SyncFailureReason.SIGA_CHANGED -> "O SIGA mudou e não conseguimos ler suas notas"
    SyncFailureReason.UNKNOWN -> "Não foi possível buscar suas notas"
}

enum class Standing { Passed, Failed, InProgress, Other }

fun standingOf(result: String): Standing = when {
    result == "Aprovado" -> Standing.Passed
    result.startsWith("Reprovado") -> Standing.Failed
    result == "Cursando" -> Standing.InProgress
    else -> Standing.Other
}

fun formatGrade(grade: Double): String {
    val tenths = (grade * 10).roundToInt()
    return "${tenths / 10},${tenths % 10}"
}

fun formatDate(isoDate: String): String = isoDate.split("-").reversed().joinToString("/")

enum class Versus { Above, Even, Below }

val Assessment.versusClass: Versus?
    get() {
        val difference = ((grade ?: return null) * 10).roundToInt() - ((classAverage ?: return null) * 10).roundToInt()
        return when {
            difference > 0 -> Versus.Above
            difference < 0 -> Versus.Below
            else -> Versus.Even
        }
    }
