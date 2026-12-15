package com.fastdatagen.generator.actions

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.ui.Messages
import com.fastdatagen.generator.detection.BlockItemResolver
import com.fastdatagen.generator.detection.NeoForgeDetector
import com.fastdatagen.generator.detection.RegistrationAnalyzer
import com.fastdatagen.generator.ui.wizard.BlockWizard
import com.fastdatagen.generator.detection.RegistryDetector

class GenerateResourceAction : AnAction() {
    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return

        val wizard = BlockWizard(project)
        if (wizard.showAndGet()) {
            val data = wizard.getBlockData()

            Messages.showInfoMessage(
                project,
                "Block: ${data.blockName}\nRegistry: ${data.registryName}",
                "Block Information"
            )
        }
    }
}