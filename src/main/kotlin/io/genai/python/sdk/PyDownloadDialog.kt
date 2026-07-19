package io.genai.python.sdk

import com.intellij.openapi.ui.ComboBox
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.panel
import javax.swing.JComponent

/** Lets the user pick which portable Go build to download. */
class PyDownloadDialog(releases: List<PyRelease>) : DialogWrapper(true) {
    private val combo = ComboBox(releases.toTypedArray())

    var selected: PyRelease? = null
        private set

    init {
        title = "Download Python Toolchain"
        init()
    }

    override fun createCenterPanel(): JComponent = panel {
        row("Go version:") {
            cell(combo).align(AlignX.FILL)
        }
        row {
            comment("Downloaded to ~/.python-portable and registered as a Python interpreter.")
        }
    }

    override fun doOKAction() {
        selected = combo.selectedItem as? PyRelease
        super.doOKAction()
    }
}
