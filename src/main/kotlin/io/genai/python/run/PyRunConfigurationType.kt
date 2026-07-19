package io.genai.python.run

import com.intellij.execution.configurations.ConfigurationTypeBase
import com.intellij.icons.AllIcons
import com.intellij.openapi.util.NotNullLazyValue

class PyRunConfigurationType : ConfigurationTypeBase(
    "PyPortableRunConfiguration",
    // "(Portable)" so it's distinct from the official Python plugin's run type on PyCharm / Ultimate.
    "Python File (Portable)",
    "Run a Python file with a portable Python interpreter",
    NotNullLazyValue.createValue { AllIcons.Actions.Execute },
) {
    init {
        addFactory(PyConfigurationFactory(this))
    }
}
