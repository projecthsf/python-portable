package io.genai.python.lang

import com.intellij.openapi.fileTypes.LanguageFileType
import com.intellij.openapi.util.IconLoader
import javax.swing.Icon

/**
 * `.py` file type. Referenced by plugin.xml via fieldName="INSTANCE" — a Kotlin `object`
 * already exposes a static `INSTANCE` field, so no extra declaration needed.
 */
object PyFileType : LanguageFileType(PyLanguage) {
    private val ICON: Icon = IconLoader.getIcon("/icons/python.svg", PyFileType::class.java.classLoader)

    override fun getName(): String = "Python File"
    override fun getDescription(): String = "Python source file"
    override fun getDefaultExtension(): String = "py"
    override fun getIcon(): Icon = ICON
}
