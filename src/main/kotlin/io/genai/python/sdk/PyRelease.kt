package io.genai.python.sdk

enum class OsFamily { WINDOWS, MAC, LINUX }

/** A single downloadable portable Python build (python-build-standalone, install_only .tar.gz). */
data class PyRelease(
    val version: String,   // e.g. "3.12.13"
    val os: OsFamily,
    val arch: String,      // display arch: arm64 / x86_64
    val url: String,
) {
    val label: String get() = "Python $version  ·  ${os.name.lowercase()}/$arch"
    override fun toString(): String = label
}
