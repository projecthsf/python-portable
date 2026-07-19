package io.genai.python.run

import com.intellij.execution.lineMarker.ExecutorAction
import com.intellij.execution.lineMarker.RunLineMarkerContributor
import com.intellij.icons.AllIcons
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import io.genai.python.lang.PyFileType

/**
 * Puts a green ▶ Run marker in the gutter at the top of every `.py` file, so a script runs with
 * one click. Anchored on the file's first visible (non-whitespace) leaf — our PSI is flat (one
 * leaf per token) — so exactly one marker appears. Clicking runs the file with the portable
 * interpreter (via [PyRunConfigurationProducer]).
 */
class PyRunLineMarkerContributor : RunLineMarkerContributor() {

    override fun getInfo(element: PsiElement): Info? {
        if (element.firstChild != null) return null                       // leaves only
        if (element.text.isBlank()) return null                           // skip whitespace leaves
        if (element.containingFile?.fileType != PyFileType) return null
        if (PsiTreeUtil.prevVisibleLeaf(element) != null) return null     // only the first token

        val actions = ExecutorAction.getActions(0)
        if (actions.isEmpty()) return null
        return Info(AllIcons.RunConfigurations.TestState.Run, actions) { "Run Python script" }
    }
}
