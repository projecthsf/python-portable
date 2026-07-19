package io.genai.python.tools

import com.intellij.execution.RunContentExecutor
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.process.OSProcessHandler
import com.intellij.execution.process.ProcessEvent
import com.intellij.execution.process.ProcessListener
import com.intellij.execution.util.ExecUtil
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.util.ThrowableComputable
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VfsUtil
import io.genai.python.sdk.PySdkManager
import io.genai.python.sdk.PySdkType
import io.genai.python.settings.PySettings
import java.io.File
import kotlin.io.path.Path

/**
 * The one-click Python bootstrap: create a virtual environment with the portable Python, register
 * it as the interpreter (and make it the default, so runs and code intelligence use it), then
 * `pip install -r requirements.txt` into it — the near-universal "set up this project" flow.
 *
 * Invoked from Tools ▸ or right-click. If you right-click a `requirements*.txt`, the venv is
 * created next to *that* file and it is what gets installed; otherwise it uses the project root's
 * `requirements.txt`. An existing `venv/` or `.venv/` is reused rather than recreated.
 */
class SetupVenvAction : AnAction() {

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = e.project != null
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val basePython = PySettings.getInstance().defaultSdk()?.homePath
            ?.let { PySdkType.findPythonExecutable(it) }
        if (basePython == null) {
            Messages.showErrorDialog(
                project,
                "No Python interpreter configured. Set one up in Settings ▸ Portable Python.",
                "Create venv",
            )
            return
        }

        // Target: a right-clicked requirements*.txt, else the project root's requirements.txt.
        val sel = e.getData(CommonDataKeys.VIRTUAL_FILE)
        val baseDir: File
        val reqFile: File?
        if (sel != null && !sel.isDirectory &&
            sel.name.startsWith("requirements") && sel.extension.equals("txt", ignoreCase = true)
        ) {
            reqFile = File(sel.path)
            baseDir = reqFile.parentFile
        } else {
            val root = project.basePath?.let { File(it) } ?: run {
                Messages.showErrorDialog(project, "No project directory.", "Create venv")
                return
            }
            baseDir = root
            reqFile = File(root, "requirements.txt").takeIf { it.isFile }
        }

        // Reuse an existing venv/.venv if present; otherwise create .venv.
        val venvDir = listOf("venv", ".venv").map { File(baseDir, it) }
            .firstOrNull { PySdkType.findPythonExecutable(it.absolutePath) != null }
            ?: File(baseDir, ".venv")

        if (PySdkType.findPythonExecutable(venvDir.absolutePath) == null) {
            try {
                val out = ProgressManager.getInstance().runProcessWithProgressSynchronously(
                    ThrowableComputable {
                        ExecUtil.execAndGetOutput(
                            GeneralCommandLine(basePython.absolutePath, "-m", "venv", venvDir.absolutePath),
                        )
                    },
                    "Creating virtual environment…",
                    true,
                    project,
                )
                if (out.exitCode != 0) {
                    Messages.showErrorDialog(
                        project,
                        "Failed to create venv:\n${out.stderr.ifBlank { out.stdout }.take(800)}",
                        "Create venv",
                    )
                    return
                }
            } catch (ex: Exception) {
                Messages.showErrorDialog(project, "Failed to create venv: ${ex.message}", "Create venv")
                return
            }
        }

        val venvPython = PySdkType.findPythonExecutable(venvDir.absolutePath) ?: run {
            Messages.showErrorDialog(project, "venv created but no python found in\n$venvDir", "Create venv")
            return
        }

        // Register the venv as the interpreter (reuse if already registered) and make it default,
        // so subsequent runs, pip and code intelligence all use it.
        val existing = PySdkManager.listSdks().firstOrNull {
            it.homePath?.let { h -> File(h).absolutePath == venvDir.absolutePath } == true
        }
        val sdk = existing ?: PySdkManager.registerFromHome(venvDir.absolutePath, "venv · ${baseDir.name}")
        if (sdk != null) PySettings.getInstance().defaultSdkName = sdk.name

        if (reqFile == null) {
            Messages.showInfoMessage(
                project,
                "Virtual environment created at\n$venvDir\nand set as the interpreter.\n\n" +
                    "No requirements.txt found to install.",
                "Virtualenv Ready",
            )
            return
        }

        // pip install -r <requirements.txt> into the venv, in a visible Run console.
        val cmd = GeneralCommandLine()
            .withExePath(venvPython.absolutePath)
            .withParameters("-m", "pip", "install", "-r", reqFile.absolutePath)
            .withWorkDirectory(baseDir.absolutePath)
        val handler = OSProcessHandler(cmd)
        handler.addProcessListener(object : ProcessListener {
            override fun processTerminated(event: ProcessEvent) {
                LocalFileSystem.getInstance().findFileByNioFile(Path(baseDir.absolutePath))?.let {
                    VfsUtil.markDirtyAndRefresh(true, true, true, it)
                }
            }
        })
        RunContentExecutor(project, handler)
            .withTitle("venv · pip install -r ${reqFile.name}")
            .withActivateToolWindow(true)
            .run()
    }
}
