package io.genai.python.lsp

import com.intellij.openapi.project.Project
import com.redhat.devtools.lsp4ij.server.ProcessStreamConnectionProvider

/**
 * Launches pylsp as `<portable-python> -m pylsp` over stdio, with PYTHONPATH pointing at the
 * isolated pip --target dir so the module resolves. [PyClientFeatures.isEnabled] gates this up
 * front, so if no interpreter or pylsp is available we never get here.
 */
class PylspConnectionProvider(project: Project) : ProcessStreamConnectionProvider() {
    init {
        val python = PylspManager.defaultPython()
        if (python != null && PylspManager.isInstalled()) {
            setCommands(listOf(python.absolutePath, "-m", "pylsp"))
            project.basePath?.let { setWorkingDirectory(it) }
            setIncludeSystemEnvironmentVariables(true)
            setUserEnvironmentVariables(PylspManager.environment())
        }
    }
}
