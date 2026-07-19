package io.genai.python.tools

import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.ComboBox
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.ui.components.JBTextField
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.Row
import com.intellij.ui.dsl.builder.panel
import javax.swing.JComponent

/**
 * Prompts for a `pip` command: a dropdown of common commands, plus a package field shown only
 * for the ones that take a package argument (install / uninstall / show).
 */
class RunPipDialog(project: Project) : DialogWrapper(project) {

    private val commandCombo = ComboBox(COMMANDS)
    private val packageField = JBTextField()
    private lateinit var packageRow: Row

    init {
        title = "Run pip"
        init()
    }

    override fun createCenterPanel(): JComponent {
        val panel = panel {
            row("Command:") { cell(commandCombo) }
            row("Package:") {
                cell(packageField).align(AlignX.FILL).comment("e.g. requests or 'flask==3.0.*'")
            }.also { packageRow = it }
        }
        commandCombo.addActionListener { syncPackageRow() }
        syncPackageRow()
        return panel
    }

    override fun getPreferredFocusedComponent(): JComponent = commandCombo

    private fun syncPackageRow() = packageRow.visible(needsPackage())

    private fun needsPackage(): Boolean = (commandCombo.selectedItem as? String) in PACKAGE_COMMANDS

    /** The pip argv, e.g. ["install", "requests"] or ["install", "-r", "requirements.txt"]. */
    val commandArgs: List<String>
        get() {
            val cmd = commandCombo.selectedItem as? String ?: return emptyList()
            val parts = cmd.split(" ")
            val pkg = packageField.text.trim()
            return if (cmd in PACKAGE_COMMANDS && pkg.isNotEmpty()) parts + pkg else parts
        }

    companion object {
        private val COMMANDS = arrayOf(
            "install", "install -r requirements.txt", "uninstall", "list", "freeze", "show",
        )
        private val PACKAGE_COMMANDS = setOf("install", "uninstall", "show")
    }
}
