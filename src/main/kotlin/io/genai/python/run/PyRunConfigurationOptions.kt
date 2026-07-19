package io.genai.python.run

import com.intellij.execution.configurations.RunConfigurationOptions

/** Persisted state for a Go run configuration. */
class PyRunConfigurationOptions : RunConfigurationOptions() {
    private val scriptPathProp = string("").provideDelegate(this, "scriptPath")
    private val sdkNameProp = string("").provideDelegate(this, "sdkName")
    private val pythonPathProp = string("").provideDelegate(this, "pythonPath")

    var scriptPath: String?
        get() = scriptPathProp.getValue(this)
        set(value) = scriptPathProp.setValue(this, value)

    var sdkName: String?
        get() = sdkNameProp.getValue(this)
        set(value) = sdkNameProp.setValue(this, value)

    var pythonPath: String?
        get() = pythonPathProp.getValue(this)
        set(value) = pythonPathProp.setValue(this, value)

    /** User environment variables for the run (e.g. ENV_FILE=.env). */
    var envs by map<String, String>()

    /** Whether to inherit the system/parent environment on top of [envs]. */
    var passParentEnvs by property(true)
}
