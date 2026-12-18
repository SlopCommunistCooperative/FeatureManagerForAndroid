package io.github.indusy55.featuremanager.service

import android.os.Handler
import android.os.Looper
import io.github.indusy55.featuremanager.R
import io.github.indusy55.featuremanager.i18n.UiMessage
import io.github.libxposed.service.HookedTarget
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

data class HookedProcessSummary(
    val pid: Int,
    val uid: Int,
    val processName: String,
    val stateName: String,
    val loadedVersionCode: Long
)

data class FrameworkStatus(
    val isConnected: Boolean = false,
    val frameworkName: String = "",
    val frameworkVersion: String = "",
    val frameworkVersionCode: Long = 0L,
    val apiVersion: Int = 0,
    val frameworkProperties: Long = 0L,
    val scopePackages: Set<String> = emptySet(),
    val runningProcesses: List<HookedProcessSummary> = emptyList(),
    val lastScopeMessage: UiMessage? = null
) {
    fun isPackageInScope(packageName: String): Boolean {
        return scopePackages.contains(packageName)
    }

    fun isProcessHooked(packageName: String): Boolean {
        return runningProcesses.any {
            it.processName == packageName || it.processName.startsWith("$packageName:")
        }
    }
}

/**
 * Manages the connection to the modern libxposed service (API 102) to inspect
 * whether the module is active, check which apps are in scope, request/remove scope,
 * and inspect running hooked processes.
 */
object FrameworkService {

    private val registered = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var xposedService: XposedService? = null

    private val _status = MutableStateFlow(FrameworkStatus())
    val status: StateFlow<FrameworkStatus> = _status.asStateFlow()
    private val _scopeEvents = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val scopeEvents: SharedFlow<UiMessage> = _scopeEvents.asSharedFlow()

    fun registerOnce() {
        if (!registered.compareAndSet(false, true)) return
        runCatching {
            XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
                override fun onServiceBind(service: XposedService) {
                    xposedService = service
                    refreshStatus()
                }

                override fun onServiceDied(service: XposedService) {
                    if (xposedService === service) {
                        xposedService = null
                    }
                    val message = UiMessage(R.string.framework_service_disconnected)
                    _status.value = FrameworkStatus(
                        isConnected = false,
                        lastScopeMessage = message
                    )
                    _scopeEvents.tryEmit(message)
                }
            })
        }
    }

    fun refreshStatus(messageOverride: UiMessage? = null) {
        val service = xposedService
        if (service == null) {
            _status.value = _status.value.copy(
                isConnected = false,
                lastScopeMessage = messageOverride ?: _status.value.lastScopeMessage
            )
            return
        }

        runCatching {
            val api = service.apiVersion
            val name = service.frameworkName.orEmpty()
            val version = service.frameworkVersion.orEmpty()
            val versionCode = service.frameworkVersionCode
            val props = service.frameworkProperties
            val scope = runCatching { service.scope.toSet() }.getOrDefault(emptySet())
            val running = if (api >= XposedService.API_102) {
                runCatching {
                    service.runningTargets.map { target: HookedTarget ->
                        HookedProcessSummary(
                            pid = target.pid,
                            uid = target.uid,
                            processName = target.processName,
                            stateName = target.state.name,
                            loadedVersionCode = target.loadedVersionCode
                        )
                    }
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }

            _status.value = FrameworkStatus(
                isConnected = true,
                frameworkName = name,
                frameworkVersion = version,
                frameworkVersionCode = versionCode,
                apiVersion = api,
                frameworkProperties = props,
                scopePackages = scope,
                runningProcesses = running,
                lastScopeMessage = messageOverride ?: _status.value.lastScopeMessage
            )
        }.onFailure { err ->
            _status.value = _status.value.copy(
                lastScopeMessage = UiMessage(
                    R.string.framework_status_read_failed,
                    listOf(err.message ?: err.javaClass.simpleName)
                )
            )
        }
    }

    fun requestScope(packages: List<String>) {
        val clean = packages.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return
        val service = xposedService
        if (service == null) {
            val message = UiMessage(R.string.framework_unavailable_scope_hint)
            _status.value = _status.value.copy(lastScopeMessage = message)
            _scopeEvents.tryEmit(message)
            return
        }

        runCatching {
            service.requestScope(clean, object : XposedService.OnScopeEventListener {
                override fun onScopeRequestApproved(approved: List<String>) {
                    mainHandler.post {
                        val message = if (approved.isEmpty()) {
                            UiMessage(R.string.snack_scope_not_approved)
                        } else {
                            UiMessage(R.string.framework_scope_added_count, listOf(approved.size))
                        }
                        refreshStatus(messageOverride = message)
                        _scopeEvents.tryEmit(message)
                    }
                }

                override fun onScopeRequestFailed(message: String) {
                    mainHandler.post {
                        val feedback = UiMessage(
                            R.string.framework_scope_request_failed,
                            listOf(message)
                        )
                        refreshStatus(messageOverride = feedback)
                        _scopeEvents.tryEmit(feedback)
                    }
                }
            })
        }.onFailure { e ->
            val message = UiMessage(
                R.string.framework_scope_request_exception,
                listOf(e.message ?: e.javaClass.simpleName)
            )
            _status.value = _status.value.copy(lastScopeMessage = message)
            _scopeEvents.tryEmit(message)
        }
    }

    fun removeScope(packages: List<String>) {
        val clean = packages.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return
        val service = xposedService
        if (service == null) {
            _scopeEvents.tryEmit(UiMessage(R.string.framework_service_not_connected))
            return
        }
        runCatching {
            service.removeScope(clean)
            val message = UiMessage(R.string.framework_scope_removed, listOf(clean.size))
            refreshStatus(messageOverride = message)
            _scopeEvents.tryEmit(message)
        }.onFailure { e ->
            val message = UiMessage(
                R.string.framework_remove_scope_failed,
                listOf(e.message ?: e.javaClass.simpleName)
            )
            refreshStatus(messageOverride = message)
            _scopeEvents.tryEmit(message)
        }
    }
}
