package io.genai.python.sdk

import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.SystemInfo
import com.intellij.openapi.util.ThrowableComputable
import com.intellij.util.io.HttpRequests
import com.intellij.util.system.CpuArch

/**
 * Portable Python catalog from astral-sh/python-build-standalone — self-contained CPython builds
 * (the same ones `uv`/`rye` use). We read the latest GitHub release and pick the `install_only`
 * `.tar.gz` for the current OS/arch, which extracts to a relocatable `python/` folder — no system
 * install. Falls back to a pinned build if the network is unavailable.
 */
object PyDownloads {

    private const val API_LATEST =
        "https://api.github.com/repos/astral-sh/python-build-standalone/releases/latest"
    private const val DL_BASE =
        "https://github.com/astral-sh/python-build-standalone/releases/download/"

    fun currentOs(): OsFamily = when {
        SystemInfo.isWindows -> OsFamily.WINDOWS
        SystemInfo.isMac -> OsFamily.MAC
        else -> OsFamily.LINUX
    }

    private fun displayArch(): String = if (CpuArch.isArm64()) "arm64" else "x86_64"

    /** The python-build-standalone target triple for the current OS/arch. */
    private fun triple(os: OsFamily): String {
        val arm = CpuArch.isArm64()
        return when (os) {
            OsFamily.MAC -> if (arm) "aarch64-apple-darwin" else "x86_64-apple-darwin"
            OsFamily.LINUX -> if (arm) "aarch64-unknown-linux-gnu" else "x86_64-unknown-linux-gnu"
            OsFamily.WINDOWS -> if (arm) "aarch64-pc-windows-msvc" else "x86_64-pc-windows-msvc"
        }
    }

    fun fetchAvailableWithProgress(project: Project?): List<PyRelease> =
        ProgressManager.getInstance().runProcessWithProgressSynchronously(
            ThrowableComputable { fetchAvailable() },
            "Fetching Available Python Versions…",
            true,
            project,
        )

    /** Blocking fetch — must be called off the EDT. Returns newest-first (one build per minor). */
    fun fetchAvailable(): List<PyRelease> = try {
        val os = currentOs()
        val tri = triple(os)
        val json = HttpRequests.request(API_LATEST)
            .productNameAsUserAgent()
            .readString()
        // e.g. cpython-3.12.13+20260623-x86_64-apple-darwin-install_only.tar.gz
        val regex = Regex("""cpython-(\d+\.\d+\.\d+)\+(\d+)-${Regex.escape(tri)}-install_only\.tar\.gz""")
        regex.findAll(json)
            .map { m -> Triple(m.groupValues[1], m.groupValues[2], m.value) }
            // keep the newest build per (version); many builds share the same version
            .groupBy { it.first }
            .map { (_, builds) -> builds.maxByOrNull { it.second }!! }
            .sortedWith(Comparator { x, y -> VERSION_KEY.compare(y.first, x.first) })
            .map { (ver, tag, file) -> PyRelease(ver, os, displayArch(), "$DL_BASE$tag/$file") }
            .ifEmpty { fallback() }
    } catch (e: Exception) {
        fallback()
    }

    private fun fallback(): List<PyRelease> {
        val os = currentOs()
        val tri = triple(os)
        val ver = "3.12.13"
        val tag = "20260623"
        return listOf(PyRelease(ver, os, displayArch(), "$DL_BASE$tag/cpython-$ver+$tag-$tri-install_only.tar.gz"))
    }

    /** Sort helper: compare dotted versions numerically (descending applied by caller). */
    private val VERSION_KEY = Comparator<String> { a, b ->
        val pa = a.split(".").map { it.toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val d = pa.getOrElse(i) { 0 }.compareTo(pb.getOrElse(i) { 0 })
            if (d != 0) return@Comparator d
        }
        0
    }
}
