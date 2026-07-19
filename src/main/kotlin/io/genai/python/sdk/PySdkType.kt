package io.genai.python.sdk

import com.intellij.openapi.projectRoots.AdditionalDataConfigurable
import com.intellij.openapi.projectRoots.SdkAdditionalData
import com.intellij.openapi.projectRoots.SdkModel
import com.intellij.openapi.projectRoots.SdkModificator
import com.intellij.openapi.projectRoots.SdkType
import com.intellij.openapi.util.IconLoader
import org.jdom.Element
import java.io.File
import javax.swing.Icon

/**
 * The "Python Portable" SDK type. Downloading/switching Python is handled by our own UI
 * (Settings ▸ Portable Python), so we keep this type out of the platform's Java-oriented SDK
 * combos: `allowCreationByUser() = false` removes both the "Add" and "Download" actions there.
 */
class PySdkType : SdkType("Python Portable") {

    override fun suggestHomePath(): String? = null

    override fun isValidSdkHome(path: String): Boolean = findPythonExecutable(path) != null

    override fun getVersionString(sdkHome: String): String? {
        val py = findPythonExecutable(sdkHome) ?: return null
        return try {
            val process = ProcessBuilder(py.absolutePath, "--version")
                .redirectErrorStream(true)
                .start()
            val out = process.inputStream.bufferedReader().readText().trim()
            process.waitFor()
            // "Python 3.12.13" -> "3.12.13"
            Regex("""(\d+\.\d+\.\d+)""").find(out)?.groupValues?.get(1)
        } catch (e: Exception) {
            null
        }
    }

    override fun suggestSdkName(currentSdkName: String?, sdkHome: String): String {
        val version = getVersionString(sdkHome)
        return if (version != null) "Python $version" else "Python"
    }

    override fun createAdditionalDataConfigurable(
        sdkModel: SdkModel,
        sdkModificator: SdkModificator,
    ): AdditionalDataConfigurable? = null

    override fun saveAdditionalData(additionalData: SdkAdditionalData, additional: Element) {}

    override fun getPresentableName(): String = "Python Portable"

    override fun getIcon(): Icon = ICON

    override fun allowCreationByUser(): Boolean = false

    companion object {
        private val ICON: Icon = IconLoader.getIcon("/icons/python.svg", PySdkType::class.java.classLoader)

        fun getInstance(): PySdkType = SdkType.findInstance(PySdkType::class.java)

        /**
         * Locate the `python` binary within an SDK home. python-build-standalone archives expand
         * into a top-level `python/` folder (home/python/bin/python3 on macOS/Linux,
         * home/python/python.exe on Windows), so we check the root, home/bin, and one level of
         * nesting (home/<sub>/bin and home/<sub>).
         */
        fun findPythonExecutable(home: String?): File? {
            if (home.isNullOrBlank()) return null
            val root = File(home)
            if (!root.exists()) return null
            val names = listOf("python3", "python", "python.exe", "python3.exe")
            val candidates = mutableListOf<File>()
            for (n in names) {
                candidates += File(File(root, "bin"), n)      // unix / venv
                candidates += File(File(root, "Scripts"), n)  // windows venv
                candidates += File(root, n)
            }
            root.listFiles()?.filter { it.isDirectory }?.forEach { sub ->
                for (n in names) {
                    candidates += File(File(sub, "bin"), n)
                    candidates += File(File(sub, "Scripts"), n)
                    candidates += File(sub, n)
                }
            }
            return candidates.firstOrNull { it.isFile }
        }
    }
}
