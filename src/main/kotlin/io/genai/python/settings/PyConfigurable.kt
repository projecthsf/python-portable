package io.genai.python.settings

import com.intellij.ide.actions.RevealFileAction
import com.intellij.openapi.options.Configurable
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.projectRoots.Sdk
import com.intellij.openapi.ui.Messages
import com.intellij.ui.ColoredListCellRenderer
import com.intellij.ui.components.JBList
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.dsl.builder.Align
import com.intellij.ui.dsl.builder.panel
import io.genai.python.lsp.CodeIntelligenceSetup
import io.genai.python.sdk.PyInterpreterActions
import io.genai.python.sdk.PySdkManager
import java.io.File
import javax.swing.DefaultListModel
import javax.swing.JComponent

/**
 * Settings ▸ Languages & Frameworks ▸ Python Portable — download, add-from-disk, and remove
 * portable Python interpreters, plus the code-intelligence toggle. Changes apply immediately.
 */
class PyConfigurable : Configurable {

    private val model = DefaultListModel<Sdk>()
    private val list = JBList(model)

    override fun getDisplayName(): String = "Python Portable"

    override fun createComponent(): JComponent {
        list.cellRenderer = object : ColoredListCellRenderer<Sdk>() {
            override fun customizeCellRenderer(
                list: javax.swing.JList<out Sdk>,
                sdk: Sdk,
                index: Int,
                selected: Boolean,
                hasFocus: Boolean,
            ) {
                append("${sdk.name}   —   ${sdk.homePath ?: "?"}")
            }
        }
        reload()

        return panel {
            row {
                comment(
                    "Python Portable toolchains. Downloads are stored under " +
                        "<code>~/.python-portable</code> and shared with Python run configurations.",
                )
            }
            row {
                cell(JBScrollPane(list)).align(Align.FILL)
            }.resizableRow()
            row {
                button("Download Python…") { downloadAction() }
                button("Add from Disk…") { addFromDiskAction() }
                button("Remove") { removeAction() }
                button("Clean Up") { cleanUpAction() }
                button("Open Folder") { openFolderAction() }
            }
            separator()
            row {
                checkBox("Code intelligence (completion, navigation, errors)")
                    .applyToComponent {
                        isSelected = PySettings.getInstance().codeIntelligenceEnabled
                        addActionListener {
                            PySettings.getInstance().codeIntelligenceEnabled = isSelected
                        }
                    }
                button(if (CodeIntelligenceSetup.isFullySetUp()) "Reinstall pylsp…" else "Enable Code Intelligence…") {
                    enableCodeIntelligenceAction()
                }
            }.rowComment(
                "Runs the official Python language server (pylsp) on the selected interpreter — fully " +
                    "offline. Also installs the free <b>LSP4IJ</b> plugin (one click, may prompt a restart).",
            )
        }
    }

    private fun reload() {
        model.clear()
        PySdkManager.listSdks().forEach { model.addElement(it) }
    }

    private fun downloadAction() = PyInterpreterActions.downloadInteractively(null) { reload() }

    private fun addFromDiskAction() = PyInterpreterActions.addFromDisk { reload() }

    private fun removeAction() {
        val sdk = list.selectedValue ?: return
        val home = sdk.homePath
        val managed = home != null &&
            File(home).absolutePath.startsWith(PySdkManager.downloadRoot().toFile().absolutePath + File.separator)

        val deleteFiles: Boolean
        if (managed) {
            val answer = Messages.showYesNoCancelDialog(
                "Remove toolchain \"${sdk.name}\"?\n\nIt was downloaded to $home.",
                "Remove Python Interpreter",
                "Remove and Delete Files",
                "Remove Only",
                "Cancel",
                Messages.getQuestionIcon(),
            )
            when (answer) {
                Messages.YES -> deleteFiles = true
                Messages.NO -> deleteFiles = false
                else -> return
            }
        } else {
            val ok = Messages.showYesNoDialog(
                "Remove toolchain \"${sdk.name}\"?\n\n(Files on disk are left untouched.)",
                "Remove Python Interpreter",
                Messages.getQuestionIcon(),
            )
            if (ok != Messages.YES) return
            deleteFiles = false
        }

        PySdkManager.remove(sdk, deleteFiles)
        reload()
    }

    private fun cleanUpAction() {
        val result = PySdkManager.cleanUp()
        reload()
        Messages.showInfoMessage(
            "Removed ${result.removed} missing toolchain(s); registered ${result.added} orphaned install(s).",
            "Clean Up Python Interpreters",
        )
    }

    private fun enableCodeIntelligenceAction() {
        val project = ProjectManager.getInstance().openProjects.firstOrNull()
        if (project == null) {
            Messages.showInfoMessage(
                "Open a project first, then use the banner on a .py file to enable code intelligence.",
                "Python Code Intelligence",
            )
            return
        }
        CodeIntelligenceSetup.enable(project) {}
    }

    private fun openFolderAction() {
        val sdk = list.selectedValue
        val dir = sdk?.homePath?.let { File(it) } ?: PySdkManager.downloadRoot().toFile()
        if (dir.exists()) RevealFileAction.openDirectory(dir)
    }

    override fun isModified(): Boolean = false

    override fun apply() {
        // Actions apply immediately; nothing to commit here.
    }
}
