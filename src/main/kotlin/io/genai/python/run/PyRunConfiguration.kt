package io.genai.python.run

import com.intellij.execution.ExecutionException
import com.intellij.execution.Executor
import com.intellij.execution.configurations.CommandLineState
import com.intellij.execution.configurations.ConfigurationFactory
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.configurations.RunConfiguration
import com.intellij.execution.configurations.RunConfigurationBase
import com.intellij.execution.configurations.RunProfileState
import com.intellij.execution.process.OSProcessHandler
import com.intellij.execution.process.ProcessHandler
import com.intellij.execution.process.ProcessTerminatedListener
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.openapi.options.SettingsEditor
import com.intellij.openapi.project.Project
import com.intellij.openapi.projectRoots.ProjectJdkTable
import io.genai.python.sdk.PySdkType
import io.genai.python.settings.PySettings
import java.io.File

class PyRunConfiguration(
    project: Project,
    factory: ConfigurationFactory,
    name: String?,
) : RunConfigurationBase<PyRunConfigurationOptions>(project, factory, name) {

    public override fun getOptions(): PyRunConfigurationOptions =
        super.getOptions() as PyRunConfigurationOptions

    var scriptPath: String?
        get() = options.scriptPath
        set(value) { options.scriptPath = value }

    var sdkName: String?
        get() = options.sdkName
        set(value) { options.sdkName = value }

    var pythonPath: String?
        get() = options.pythonPath
        set(value) { options.pythonPath = value }

    var envs: MutableMap<String, String>
        get() = options.envs
        set(value) { options.envs = value }

    var passParentEnvs: Boolean
        get() = options.passParentEnvs
        set(value) { options.passParentEnvs = value }

    override fun getConfigurationEditor(): SettingsEditor<out RunConfiguration> =
        PySettingsEditor(project)

    override fun getState(executor: Executor, environment: ExecutionEnvironment): RunProfileState {
        return object : CommandLineState(environment) {
            @Throws(ExecutionException::class)
            override fun startProcess(): ProcessHandler {
                val script = scriptPath?.takeIf { it.isNotBlank() }
                    ?: throw ExecutionException("No Python file specified")
                val python = resolvePython()
                    ?: throw ExecutionException(
                        "No Python interpreter configured — pick a Python SDK or set an interpreter path",
                    )

                val cmd = GeneralCommandLine()
                cmd.exePath = python
                cmd.addParameter(script)
                // Run from the script's directory, so relative paths resolve intuitively.
                File(script).parentFile?.let { cmd.setWorkDirectory(it) }
                cmd.withEnvironment(options.envs)
                cmd.withParentEnvironmentType(
                    if (options.passParentEnvs) GeneralCommandLine.ParentEnvironmentType.CONSOLE
                    else GeneralCommandLine.ParentEnvironmentType.NONE,
                )

                val handler = OSProcessHandler(cmd)
                ProcessTerminatedListener.attach(handler)
                return handler
            }
        }
    }

    /** An explicit interpreter path wins; then the SDK pinned on this config; else the default. */
    private fun resolvePython(): String? {
        pythonPath?.takeIf { it.isNotBlank() }?.let { return it }

        val name = sdkName?.takeIf { it.isNotBlank() }
        val pinned = name?.let { ProjectJdkTable.getInstance().findJdk(it) }
        pinned?.homePath?.let { PySdkType.findPythonExecutable(it) }?.let { return it.absolutePath }

        val default = PySettings.getInstance().defaultSdk()
        return default?.homePath?.let { PySdkType.findPythonExecutable(it)?.absolutePath }
    }
}
