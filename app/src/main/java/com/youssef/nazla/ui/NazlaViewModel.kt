package com.youssef.nazla.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.youssef.nazla.data.AppFacts
import com.youssef.nazla.data.PackageRepository
import com.youssef.nazla.data.RiskLevel
import com.youssef.nazla.data.RiskRead
import com.youssef.nazla.data.Settings
import com.youssef.nazla.risk.RiskEngine
import com.youssef.nazla.update.UpdateChecker
import com.youssef.nazla.update.UpdateInfo
import com.youssef.nazla.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class NazlaViewModel(application: Application) : AndroidViewModel(application) {

    val repo = PackageRepository(application)
    val settings = Settings(application)
    private val updateChecker = UpdateChecker(application)

    private val _apps = MutableStateFlow<List<AppFacts>>(emptyList())
    val apps: StateFlow<List<AppFacts>> = _apps

    private val _risk = MutableStateFlow<Map<String, RiskRead>>(emptyMap())
    val risk: StateFlow<Map<String, RiskRead>> = _risk

    private val _scanning = MutableStateFlow(true)
    val scanning: StateFlow<Boolean> = _scanning

    private val _lastScan = MutableStateFlow(0L)
    val lastScan: StateFlow<Long> = _lastScan

    private val _update = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val update: StateFlow<UpdateState> = _update

    init {
        if (settings.autoScan.value) scan()
    }

    fun scan() {
        viewModelScope.launch {
            _scanning.value = true
            val includeSystem = !settings.hideSystem.value
            val list = repo.scan(includeSystem)
            val reads = withContext(Dispatchers.Default) {
                list.associate { it.packageName to RiskEngine.evaluate(it) }
            }
            _apps.value = list
            _risk.value = reads
            _lastScan.value = System.currentTimeMillis()
            _scanning.value = false
        }
    }

    fun riskOf(app: AppFacts): RiskRead =
        _risk.value[app.packageName] ?: RiskRead(RiskLevel.FINE, emptyList())

    fun levelOf(app: AppFacts): RiskLevel = riskOf(app).level

    fun countByLevel(): Triple<Int, Int, Int> {
        var fine = 0
        var watch = 0
        var high = 0
        _apps.value.forEach {
            when (levelOf(it)) {
                RiskLevel.FINE -> fine++
                RiskLevel.WATCH -> watch++
                RiskLevel.HIGH -> high++
            }
        }
        return Triple(fine, watch, high)
    }

    fun checkUpdate() {
        viewModelScope.launch {
            _update.value = UpdateState.Checking
            val result = runCatching { updateChecker.check() }
            _update.value = result.fold(
                onSuccess = { info ->
                    if (info != null && info.versionCode > com.youssef.nazla.BuildConfig.VERSION_CODE.toLong()) {
                        UpdateState.Available(info)
                    } else {
                        UpdateState.UpToDate
                    }
                },
                onFailure = { UpdateState.Failed(it.message ?: "error") }
            )
        }
    }

    fun downloadUpdate(info: UpdateInfo) {
        viewModelScope.launch {
            _update.value = UpdateState.Downloading(0)
            val result = runCatching {
                updateChecker.download(info) { progress ->
                    _update.value = UpdateState.Downloading(progress)
                }
            }
            _update.value = result.fold(
                onSuccess = { file -> UpdateState.Ready(file, info) },
                onFailure = { UpdateState.Failed(it.message ?: "download") }
            )
        }
    }

    fun installUpdate(file: File) {
        if (updateChecker.canInstall()) {
            updateChecker.install(file)
        } else {
            updateChecker.openInstallPermission()
        }
    }

    fun openInstallPermission() = updateChecker.openInstallPermission()

    fun canInstall(): Boolean = updateChecker.canInstall()
}
