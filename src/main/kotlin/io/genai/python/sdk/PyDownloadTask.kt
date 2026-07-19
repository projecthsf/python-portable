package io.genai.python.sdk

import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.roots.ui.configuration.projectRoot.SdkDownloadTask
import com.intellij.util.io.Decompressor
import com.intellij.util.io.HttpRequests
import java.nio.file.Files
import java.nio.file.Path

/**
 * Downloads a portable Python build into [homeDir] and extracts it. python-build-standalone's
 * install_only archives expand into a top-level `python/` folder, so the interpreter ends up at
 * [homeDir]/python; [PySdkType.findPythonExecutable] then locates `python/bin/python3` within it.
 */
class PyDownloadTask(
    private val release: PyRelease,
    private val homeDir: Path,
) : SdkDownloadTask {

    override fun getSuggestedSdkName(): String = "Python ${release.version}"
    override fun getPlannedHomeDir(): String = homeDir.toString()
    override fun getPlannedVersion(): String = release.version

    override fun doDownload(indicator: ProgressIndicator) {
        indicator.isIndeterminate = false
        indicator.text = "Downloading Python ${release.version}…"
        Files.createDirectories(homeDir)
        val tmp = Files.createTempFile("python-", ".tar.gz")
        try {
            HttpRequests.request(release.url).saveToFile(tmp.toFile(), indicator)
            indicator.text = "Extracting Python ${release.version}…"
            Decompressor.Tar(tmp).extract(homeDir)
        } finally {
            Files.deleteIfExists(tmp)
        }
    }
}
