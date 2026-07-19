package io.genai.python.lang

import com.intellij.psi.tree.IElementType

object PyTokenTypes {
    @JvmField val KEYWORD = IElementType("PY_KEYWORD", PyLanguage)
    @JvmField val IDENTIFIER = IElementType("PY_IDENTIFIER", PyLanguage)
    @JvmField val STRING = IElementType("PY_STRING", PyLanguage)
    @JvmField val NUMBER = IElementType("PY_NUMBER", PyLanguage)
    @JvmField val LINE_COMMENT = IElementType("PY_LINE_COMMENT", PyLanguage)
    // Python has no block comments (triple-quoted strings are STRING); kept so the shared
    // ParserDefinition comment token set compiles.
    @JvmField val BLOCK_COMMENT = IElementType("PY_BLOCK_COMMENT", PyLanguage)
    @JvmField val OPERATOR = IElementType("PY_OPERATOR", PyLanguage)

    /** Python keywords (incl. True/False/None and the soft keywords match/case). */
    val KEYWORDS: Set<String> = setOf(
        "False", "None", "True", "and", "as", "assert", "async", "await", "break",
        "class", "continue", "def", "del", "elif", "else", "except", "finally", "for",
        "from", "global", "if", "import", "in", "is", "lambda", "nonlocal", "not", "or",
        "pass", "raise", "return", "try", "while", "with", "yield", "match", "case",
    )
}
