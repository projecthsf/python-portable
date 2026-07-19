package io.genai.python.lang

import com.intellij.lexer.Lexer
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors as Colors
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.editor.colors.TextAttributesKey.createTextAttributesKey as key
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase
import com.intellij.psi.tree.IElementType

class PySyntaxHighlighter : SyntaxHighlighterBase() {

    override fun getHighlightingLexer(): Lexer = PyLexer()

    override fun getTokenHighlights(tokenType: IElementType?): Array<TextAttributesKey> =
        when (tokenType) {
            PyTokenTypes.KEYWORD -> pack(KEYWORD)
            PyTokenTypes.STRING -> pack(STRING)
            PyTokenTypes.NUMBER -> pack(NUMBER)
            PyTokenTypes.LINE_COMMENT, PyTokenTypes.BLOCK_COMMENT -> pack(LINE_COMMENT)
            PyTokenTypes.IDENTIFIER -> pack(IDENTIFIER)
            PyTokenTypes.OPERATOR -> pack(OPERATOR)
            else -> EMPTY
        }

    companion object {
        val KEYWORD: TextAttributesKey = key("PY_KEYWORD", Colors.KEYWORD)
        val STRING: TextAttributesKey = key("PY_STRING", Colors.STRING)
        val NUMBER: TextAttributesKey = key("PY_NUMBER", Colors.NUMBER)
        val LINE_COMMENT: TextAttributesKey = key("PY_LINE_COMMENT", Colors.LINE_COMMENT)
        val IDENTIFIER: TextAttributesKey = key("PY_IDENTIFIER", Colors.IDENTIFIER)
        val OPERATOR: TextAttributesKey = key("PY_OPERATOR", Colors.OPERATION_SIGN)
        private val EMPTY = emptyArray<TextAttributesKey>()
    }
}
