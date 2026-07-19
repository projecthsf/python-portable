package io.genai.python.notify

import com.intellij.openapi.fileEditor.FileEditor
import com.intellij.openapi.fileTypes.FileTypeManager
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.EditorNotificationPanel
import com.intellij.ui.EditorNotificationProvider
import com.intellij.ui.EditorNotifications
import io.genai.python.lang.PyFileType
import io.genai.python.lang.PyFiles
import io.genai.python.lsp.CodeIntelligenceSetup
import io.genai.python.settings.PyConfigurable
import io.genai.python.settings.PySettings
import io.genai.python.sdk.PySdkType
import java.util.function.Function
import javax.swing.JComponent

/**
 * On a `.py` file where our language layer is active (IDEs without native Python support), offer a
 * single click to turn on code intelligence (install pylsp + LSP4IJ). Disappears once both are
 * present. On PyCharm / Ultimate the native Python support handles this, so we stay quiet.
 */
class PyCodeIntelligenceNotificationProvider : EditorNotificationProvider {

    override fun collectNotificationData(
        project: Project,
        file: VirtualFile,
    ): Function<in FileEditor, out JComponent?>? {
        if (file.extension?.lowercase() !in PyFiles.EXTENSIONS) return null
        if (FileTypeManager.getInstance().getFileTypeByExtension("py") != PyFileType) return null

        val settings = PySettings.getInstance()
        if (!settings.codeIntelligenceEnabled) return null
        val hasToolchain = settings.defaultSdk()?.homePath
            ?.let { PySdkType.findPythonExecutable(it) } != null
        if (!hasToolchain) return null

        if (CodeIntelligenceSetup.isFullySetUp()) return null

        return Function { fileEditor ->
            EditorNotificationPanel(fileEditor, EditorNotificationPanel.Status.Info).apply {
                text("Turn on Python code intelligence — completion, go-to-definition and error highlighting.")
                createActionLabel("Enable code intelligence") {
                    CodeIntelligenceSetup.enable(project) {
                        EditorNotifications.getInstance(project).updateAllNotifications()
                    }
                }
                createActionLabel("Settings…") {
                    ShowSettingsUtil.getInstance().showSettingsDialog(project, PyConfigurable::class.java)
                }
            }
        }
    }
}
