package io.genai.python.notify

import com.intellij.openapi.fileEditor.FileEditor
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.EditorNotificationPanel
import com.intellij.ui.EditorNotificationProvider
import com.intellij.ui.EditorNotifications
import io.genai.python.lang.PyFiles
import io.genai.python.sdk.PyInterpreterActions
import io.genai.python.settings.PySettings
import io.genai.python.settings.PyConfigurable
import java.util.function.Function
import javax.swing.JComponent

/**
 * On a .py file, if no Python interpreter is configured yet, show a banner offering to download or add
 * one. Disappears automatically once a toolchain exists.
 */
class PySetupNotificationProvider : EditorNotificationProvider {

    override fun collectNotificationData(
        project: Project,
        file: VirtualFile,
    ): Function<in FileEditor, out JComponent?>? {
        if (file.extension?.lowercase() !in PyFiles.EXTENSIONS) return null
        if (PySettings.getInstance().defaultSdk() != null) return null

        return Function { fileEditor ->
            EditorNotificationPanel(fileEditor, EditorNotificationPanel.Status.Info).apply {
                text("No Python interpreter configured — set one up to run this file.")
                createActionLabel("Download Python…") {
                    PyInterpreterActions.downloadInteractively(project) { refresh(project) }
                }
                createActionLabel("Add from Disk…") {
                    PyInterpreterActions.addFromDisk { refresh(project) }
                }
                createActionLabel("Settings…") {
                    ShowSettingsUtil.getInstance().showSettingsDialog(project, PyConfigurable::class.java)
                }
            }
        }
    }

    private fun refresh(project: Project) {
        EditorNotifications.getInstance(project).updateAllNotifications()
    }
}
