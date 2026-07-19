package io.genai.python.lang

import com.intellij.lang.Language

/**
 * The Go language for this plugin.
 *
 * The ID is deliberately **"PyPortable"**, NOT "go": IntelliJ requires language IDs to be
 * globally unique, and the official JetBrains Go plugin (org.jetbrains.plugins.go, on PyCharm /
 * IDEA Ultimate) already registers ID "go". A distinct ID lets us coexist quietly; the display
 * name is still "Go". The ID must match the `language=` attributes in plugin.xml.
 */
object PyLanguage : Language("PyPortable") {
    override fun getDisplayName(): String = "Python"
}
