package com.fastdatagen.generator.windows

import com.fastdatagen.generator.detection.BlockItemResolver
import com.fastdatagen.generator.detection.NeoForgeDetector
import com.fastdatagen.generator.detection.RegistrationAnalyzer
import com.fastdatagen.generator.detection.RegistryDetector
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.content.ContentFactory
import com.intellij.openapi.application.ReadAction
import javax.swing.*
import java.awt.BorderLayout

class TestWindow : ToolWindowFactory {

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val panel = JPanel(BorderLayout())

        val title = JLabel("NeoForge Generator")
        val generateButton = JButton("Generate Resource")

        generateButton.addActionListener {
            registrationAnalysis(project)
        }

        panel.add(title, BorderLayout.NORTH)
        panel.add(generateButton, BorderLayout.CENTER)

        val content = ContentFactory.getInstance()
            .createContent(panel, "", false)

        toolWindow.contentManager.addContent(content)
    }

    fun registrationAnalysis(project: Project) {
        object : Task.Backgroundable(
            project,
            "Analyzing NeoForge registrations...",
            true
        ) {
            override fun run(indicator: ProgressIndicator) {
                indicator.isIndeterminate = true
                val report = ReadAction.compute<String, RuntimeException> {

                    indicator.text = "Detecting NeoForge project..."
                    val info = NeoForgeDetector().detect(project)
                    if (info == null) {
                        return@compute null
                    }

                    indicator.text = "Detecting registries..."
                    val registries = RegistryDetector().detect(project)
                    if (registries == null) {
                        return@compute null
                    }

                    indicator.text = "Analyzing registrations..."
                    val analysis = RegistrationAnalyzer().analyze(
                        project,
                        registries
                    )

                    indicator.text = "Resolving BlockItems..."
                    val blockItemResolver = BlockItemResolver()
                    val blockItemResolution = blockItemResolver.resolve(
                        project,
                        registries
                    )

                    buildString {
                        appendLine("========== REGISTRATION ANALYSIS ==========")
                        appendLine()
                        analysis.methods.forEach { info ->
                            appendLine("Method: ${info.method.name}")
                            appendLine("Class: ${info.method.containingClass?.name}")
                            appendLine("Blocks: ${info.registersBlocks}")
                            appendLine("Items: ${info.registersItems}")
                            appendLine("BlockItem: ${info.createsBlockItem}")
                            appendLine("Generic: ${info.isGeneric}")
                            appendLine("Calls: ${info.calls}")
                            appendLine()
                        }
                        appendLine("========== BLOCK ITEM RESOLUTION ==========")
                        appendLine()
                        appendLine("Detected blocks: ${blockItemResolution.blockFields.size}")
                        appendLine("Detected BlockItems: ${blockItemResolution.associations.size}")
                        appendLine("Blocks without Item: ${blockItemResolution.blocksWithoutItem.size}")
                        appendLine("Unresolved associations: ${blockItemResolution.unresolvedAssociations.size}")
                        appendLine()
                        appendLine("========== ASSOCIATIONS ==========")
                        blockItemResolution.associations.forEach { association ->
                            appendLine(
                                "Block: ${association.blockField?.name} -> " +
                                        "Item: ${association.registrationName}"
                            )
                            appendLine("Indirect: ${association.isIndirect}")
                            appendLine()
                        }
                        appendLine("========== MISSING BLOCK ITEMS ==========")
                        blockItemResolution.blocksWithoutItem.forEach { field ->
                            appendLine(
                                "${field.containingClass?.name}.${field.name}"
                            )
                        }
                        appendLine()
                        appendLine("========== UNRESOLVED ==========")
                        blockItemResolution.unresolvedAssociations.forEach { association ->
                            appendLine("Registration: ${association.registrationName}")
                            appendLine("Method: ${association.registrationMethod.name}")
                        }
                    }
                }

                com.intellij.openapi.application.ApplicationManager
                    .getApplication()
                    .invokeLater {
                        if (project.isDisposed) return@invokeLater
                        when {
                            report == null -> {
                                Messages.showWarningDialog(
                                    project,
                                    "Unable to detect NeoForge project or registries.",
                                    "NeoForge Generator"
                                )
                            }
                            else -> {
                                Messages.showMessageDialog(
                                    project,
                                    report.ifBlank {
                                        "No registration methods found."
                                    },
                                    "Registration Analysis",
                                    null
                                )
                            }
                        }
                    }
            }
        }.queue()
    }
}