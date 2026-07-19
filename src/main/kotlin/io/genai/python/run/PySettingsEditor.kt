package io.genai.python.run

import com.intellij.execution.configuration.EnvironmentVariablesComponent
import com.intellij.execution.configuration.EnvironmentVariablesData
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.options.SettingsEditor
import com.intellij.openapi.project.Project
import com.intellij.openapi.projectRoots.ProjectJdkTable
import com.intellij.openapi.ui.ComboBox
import com.intellij.openapi.ui.TextBrowseFolderListener
import com.intellij.openapi.ui.TextFieldWithBrowseButton
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.panel
import io.genai.python.sdk.PySdkType
import javax.swing.JComponent

class PySettingsEditor(project: Project) : SettingsEditor<PyRunConfiguration>() {

    private val sdkCombo = ComboBox<String>()
    private val pythonField = TextFieldWithBrowseButton()
    private val scriptField = TextFieldWithBrowseButton()
    private val envComponent = EnvironmentVariablesComponent()

    init {
        sdkCombo.addItem(NONE)
        ProjectJdkTable.getInstance().getSdksOfType(PySdkType.getInstance()).forEach {
            sdkCombo.addItem(it.name)
        }
        scriptField.addBrowseFolderListener(
            TextBrowseFolderListener(
                FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor().withTitle("Select Python File"),
                project,
            ),
        )
        pythonField.addBrowseFolderListener(
            TextBrowseFolderListener(
                FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor().withTitle("Select Python executable"),
                project,
            ),
        )
    }

    override fun createEditor(): JComponent = panel {
        row("Python interpreter:") {
            cell(sdkCombo).align(AlignX.FILL)
        }
        row("Or python executable:") {
            cell(pythonField).align(AlignX.FILL)
        }.rowComment("Overrides the SDK above when set.")
        row("Go file:") {
            cell(scriptField).align(AlignX.FILL)
        }
        row {
            cell(envComponent).align(AlignX.FILL)
        }
    }

    override fun resetEditorFrom(s: PyRunConfiguration) {
        sdkCombo.selectedItem = s.sdkName?.takeIf { it.isNotBlank() } ?: NONE
        pythonField.text = s.pythonPath.orEmpty()
        scriptField.text = s.scriptPath.orEmpty()
        envComponent.envData = EnvironmentVariablesData.create(s.envs, s.passParentEnvs)
    }

    override fun applyEditorTo(s: PyRunConfiguration) {
        val selected = sdkCombo.selectedItem as? String
        s.sdkName = if (selected == null || selected == NONE) "" else selected
        s.pythonPath = pythonField.text.trim()
        s.scriptPath = scriptField.text.trim()
        val data = envComponent.envData
        s.envs = HashMap(data.envs)
        s.passParentEnvs = data.isPassParentEnvs
    }

    companion object {
        private const val NONE = "<none>"
    }
}
