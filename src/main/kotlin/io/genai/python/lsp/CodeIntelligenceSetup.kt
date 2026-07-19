package io.genai.python.lsp

import com.intellij.ide.plugins.PluginManager
import com.intellij.openapi.extensions.PluginId
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.util.ThrowableComputable

/**
 * One-click setup for Python code intelligence. Two prerequisites the user would otherwise have to
 * piece together:
 *   1. pylsp — installed with the portable toolchain (`go install …pylsp@latest`).
 *   2. LSP4IJ — a JetBrains Marketplace plugin. We open the Plugins screen so the user installs
 *      it with one click, then restarts.
 *
 * Programmatic plugin install is intentionally avoided: the APIs for it are in the frontend-split
 * `app-client` module or marked `@ApiStatus.Internal` — both fail the JetBrains Plugin Verifier.
 * Opening the Plugins screen via its public configurable id is the supported, verifier-clean path.
 */
object CodeIntelligenceSetup {

    const val LSP4IJ_ID = "com.redhat.devtools.lsp4ij"
    private const val PLUGINS_CONFIGURABLE_ID = "preferences.pluginManager"

    fun isLsp4ijInstalled(): Boolean =
        PluginManager.isPluginInstalled(PluginId.getId(LSP4IJ_ID))

    /** Both prerequisites present — code intelligence can actually run. */
    fun isFullySetUp(): Boolean = isLsp4ijInstalled() && PylspManager.isInstalled()

    /**
     * Install pylsp (if missing), then — if LSP4IJ isn't installed — open the Plugins screen.
     * [onChanged] runs after the pylsp step so callers can refresh banners. Must run on the EDT.
     */
    fun enable(project: Project, onChanged: () -> Unit) {
        if (!PylspManager.isInstalled()) {
            val go = PylspManager.defaultPython()
            if (go == null) {
                Messages.showErrorDialog(
                    project,
                    "No Python interpreter configured yet. Download one in Settings ▸ Python Portable first.",
                    "Python Code Intelligence",
                )
                return
            }
            try {
                ProgressManager.getInstance().runProcessWithProgressSynchronously(
                    ThrowableComputable { PylspManager.install(go) },
                    "Installing pylsp…",
                    true,
                    project,
                )
                onChanged()
            } catch (e: Exception) {
                Messages.showErrorDialog(project, "Failed to install pylsp: ${e.message}", "Python Code Intelligence")
                return
            }
        }

        if (!isLsp4ijInstalled()) {
            Messages.showInfoMessage(
                project,
                "pylsp is ready. One step left: in the Plugins window that opens, go to " +
                    "<b>Marketplace</b>, search <b>LSP4IJ</b>, click <b>Install</b>, then restart the IDE.",
                "Enable Python Code Intelligence",
            )
            ShowSettingsUtil.getInstance().showSettingsDialog(project, PLUGINS_CONFIGURABLE_ID)
        } else {
            onChanged()
        }
    }
}
