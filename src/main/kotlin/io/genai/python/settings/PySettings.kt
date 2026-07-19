package io.genai.python.settings

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.intellij.openapi.projectRoots.Sdk
import io.genai.python.sdk.PySdkManager
import io.genai.python.sdk.PySdkType

/**
 * Remembers which Python interpreter is the "current" one. Application-level, since the toolchains
 * (SDKs) are application-level. Run configs with no explicit toolchain fall back to this.
 */
@Service(Service.Level.APP)
@State(name = "PyPortable", storages = [Storage("python-portable.xml")])
class PySettings : PersistentStateComponent<PySettings.State> {

    class State {
        var defaultSdkName: String? = null
        // Code intelligence (pylsp completion, navigation, errors). Default ON — the headline
        // feature beyond "run a file". Gated via PyClientFeatures.isEnabled.
        var codeIntelligenceEnabled: Boolean = true
    }

    private var myState = State()

    override fun getState(): State = myState
    override fun loadState(state: State) {
        myState = state
    }

    var defaultSdkName: String?
        get() = myState.defaultSdkName
        set(value) { myState.defaultSdkName = value }

    var codeIntelligenceEnabled: Boolean
        get() = myState.codeIntelligenceEnabled
        set(value) { myState.codeIntelligenceEnabled = value }

    /** The selected interpreter, restricted to ones that still exist on disk, falling back to
     *  the first usable install. */
    fun defaultSdk(): Sdk? {
        val usable = PySdkManager.listSdks().filter { PySdkType.findPythonExecutable(it.homePath) != null }
        return usable.firstOrNull { it.name == myState.defaultSdkName } ?: usable.firstOrNull()
    }

    companion object {
        fun getInstance(): PySettings = service()
    }
}
