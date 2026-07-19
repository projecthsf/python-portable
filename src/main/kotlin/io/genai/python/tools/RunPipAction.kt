package io.genai.python.tools

import com.intellij.execution.RunContentExecutor
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.process.OSProcessHandler
import com.intellij.execution.process.ProcessEvent
import com.intellij.execution.process.ProcessListener
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VfsUtil
import io.genai.python.sdk.PySdkType
import io.genai.python.settings.PySettings
import kotlin.io.path.Path

/**
 * Runs a `pip` command with the portable Python — `<python> -m pip <args>` — in a Run console,
 * using the project directory as the working dir. No system Python/pip needed.
 */
class RunPipAction : AnAction() {

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = e.project != null
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val base = project.basePath ?: run {
            Messages.showErrorDialog(project, "No project directory.", "Run pip")
            return
        }

        val python = PySettings.getInstance().defaultSdk()?.homePath
            ?.let { PySdkType.findPythonExecutable(it) }
        if (python == null) {
            Messages.showErrorDialog(
                project,
                "No Python interpreter configured. Set one up in Settings ▸ Portable Python.",
                "Run pip",
            )
            return
        }

        val dialog = RunPipDialog(project)
        if (!dialog.showAndGet()) return
        val args = dialog.commandArgs
        if (args.isEmpty()) return

        val cmd = GeneralCommandLine()
            .withExePath(python.absolutePath)
            .withParameters(buildList { add("-m"); add("pip"); addAll(args) })
            .withWorkDirectory(base)
        val handler = OSProcessHandler(cmd)
        handler.addProcessListener(object : ProcessListener {
            override fun processTerminated(event: ProcessEvent) {
                LocalFileSystem.getInstance().findFileByNioFile(Path(base))?.let {
                    VfsUtil.markDirtyAndRefresh(true, true, true, it)
                }
            }
        })
        RunContentExecutor(project, handler)
            .withTitle("pip ${args.joinToString(" ")}")
            .withActivateToolWindow(true)
            .run()
    }
}
