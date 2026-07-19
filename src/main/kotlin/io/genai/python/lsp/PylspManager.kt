package io.genai.python.lsp

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.util.ExecUtil
import io.genai.python.sdk.PySdkManager
import io.genai.python.sdk.PySdkType
import java.io.File
import java.nio.file.Files
import java.nio.file.Path

/**
 * Locates (and, on request, installs) python-lsp-server (pylsp) — the language server that powers
 * code intelligence. It's pip-installed into an isolated directory using the portable Python, so
 * it runs on the exact interpreter the user already has (no Node.js, no system install). One-time
 * (~10–30s, needs network).
 */
object PylspManager {

    /** Isolated install target so we never touch the interpreter's own site-packages. */
    private fun lspDir(): Path = PySdkManager.downloadRoot().resolve("lsp")

    fun isInstalled(): Boolean = Files.isDirectory(lspDir().resolve("pylsp"))

    /** Environment that puts the pip --target dir on PYTHONPATH so `python -m pylsp` resolves. */
    fun environment(): Map<String, String> = mapOf("PYTHONPATH" to lspDir().toString())

    /** The current default interpreter's python binary, or null if none configured. */
    fun defaultPython(): File? =
        io.genai.python.settings.PySettings.getInstance().defaultSdk()?.homePath
            ?.let { PySdkType.findPythonExecutable(it) }

    /**
     * Install pylsp with the given portable python via pip. Blocking (~10–30s) — call off the EDT.
     * Throws on failure with the command output.
     */
    fun install(python: File) {
        val dir = lspDir()
        Files.createDirectories(dir)
        val cmd = GeneralCommandLine(
            python.absolutePath, "-m", "pip", "install", "--upgrade",
            "--target", dir.toString(), "python-lsp-server",
        )
        val output = ExecUtil.execAndGetOutput(cmd)
        if (output.exitCode != 0 || !isInstalled()) {
            throw RuntimeException(
                "pip install python-lsp-server failed (exit ${output.exitCode}).\n" +
                    output.stderr.ifBlank { output.stdout }.take(1000),
            )
        }
    }

    /** Alias used by the settings "Reinstall pylsp" path. */
    fun download(python: File): Path {
        install(python)
        return lspDir()
    }
}
