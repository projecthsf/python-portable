package io.genai.python.run

import com.intellij.execution.configurations.ConfigurationFactory
import com.intellij.execution.configurations.ConfigurationType
import com.intellij.execution.configurations.RunConfiguration
import com.intellij.execution.configurations.RunConfigurationOptions
import com.intellij.openapi.project.Project

class PyConfigurationFactory(type: ConfigurationType) : ConfigurationFactory(type) {
    override fun getId(): String = "PyPortableRun"

    override fun createTemplateConfiguration(project: Project): RunConfiguration =
        PyRunConfiguration(project, this, "Python")

    override fun getOptionsClass(): Class<out RunConfigurationOptions> =
        PyRunConfigurationOptions::class.java
}
