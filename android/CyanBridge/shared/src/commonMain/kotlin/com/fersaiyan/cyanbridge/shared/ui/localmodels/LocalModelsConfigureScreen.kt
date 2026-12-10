package com.fersaiyan.cyanbridge.shared.ui.localmodels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.fersaiyan.cyanbridge.shared.accessibility.AccessibleMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.fersaiyan.cyanbridge.shared.localmodels.LocalModelCatalogUiItem
import com.fersaiyan.cyanbridge.shared.localmodels.LocalModelDownloadUiState
import com.fersaiyan.cyanbridge.shared.localmodels.LocalModelOptionField
import com.fersaiyan.cyanbridge.shared.localmodels.LocalModelsPlatformFeatures
import com.fersaiyan.cyanbridge.shared.localmodels.LocalModelTextField
import com.fersaiyan.cyanbridge.shared.localmodels.LocalModelToggleField
import com.fersaiyan.cyanbridge.shared.localmodels.LocalModelsAction
import com.fersaiyan.cyanbridge.shared.localmodels.LocalModelsConfigureUiState
import com.fersaiyan.cyanbridge.shared.localmodels.LocalModelsSection
import com.fersaiyan.cyanbridge.shared.ui.components.CyanBridgeTransferProgress

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalModelsConfigureScreen(
    state: LocalModelsConfigureUiState,
    onAction: (LocalModelsAction) -> Unit,
    features: LocalModelsPlatformFeatures = LocalModelsPlatformFeatures(),
    // Called as the user types in the catalog search field (shown when state.catalogSearch is set).
    onCatalogSearchQueryChange: (String) -> Unit = {},
    /** Accessible mode opens the simple page (AccessibleLocalModelsScreen) first. */
    accessible: Boolean = AccessibleMode.isOn,
) {
    var showAllOptions by rememberSaveable { mutableStateOf(false) }
    if (accessible && !showAllOptions) {
        AccessibleLocalModelsScreen(state, onAction, onShowAllOptions = { showAllOptions = true })
        return
    }
    var showUnsavedChangesDialog by rememberSaveable { mutableStateOf(false) }
    val requestBack = {
        if (state.hasUnsavedChanges) showUnsavedChangesDialog = true
        else onAction(LocalModelsAction.Back)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Modelos locais") },
                navigationIcon = {
                    IconButton(onClick = requestBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = state.download.isInFlight || state.download.message.isNotBlank(),
                enter = fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()) + expandVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
                exit = fadeOut(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()) + shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
            ) {
                Surface(tonalElevation = 6.dp, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().padding(16.dp)) {
                        DownloadProgressCard(state.download, onAction)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .testTag("local_models_configure"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ScreenCard("Modelo em uso", hero = true) {
                    Text(state.engineStatus, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (state.deviceSummary.isNotBlank()) SupportingText(state.deviceSummary)
                    SupportingText(state.selectedModelStatus)
                    if (state.installedModels.isNotEmpty()) {
                        ChoiceField(
                            label = "Modelo escolhido",
                            value = state.installedModels.firstOrNull { it.id == state.selectedInstalledModelId }?.label.orEmpty(),
                            options = state.installedModels.map { it.label },
                            onSelected = { index ->
                                state.installedModels.getOrNull(index)?.let {
                                    onAction(LocalModelsAction.SelectInstalledModel(it.id))
                                }
                            },
                        )
                    } else {
                        Text(
                            state.emptyStateMessage.ifBlank { "Nenhum modelo instalado neste celular." },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ActionRow(
                        primaryLabel = "Importar modelo",
                        onPrimary = { onAction(LocalModelsAction.ImportModel) },
                        secondaryLabel = "Atualizar",
                        onSecondary = { onAction(LocalModelsAction.Refresh) },
                    )
                    if (state.selectedInstalledModelId != null) {
                        ActionRow(
                            primaryLabel = "Sobre o modelo",
                            onPrimary = { onAction(LocalModelsAction.ShowSelectedModelInfo) },
                            secondaryLabel = "Liberar memória",
                            onSecondary = { onAction(LocalModelsAction.UnloadSelectedModel) },
                        )
                    }
                }
            }

            state.weakPhone?.let { weak ->
                item {
                    ScreenCard(weak.title) {
                        SupportingText(weak.text)
                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("local_models_weak_phone_cloud"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(weak.cloudLabel)
                                SupportingText(weak.cloudSummary)
                            }
                            Switch(checked = weak.useCloud, onCheckedChange = { onAction(LocalModelsAction.SetWeakPhoneCloud(it)) })
                        }
                    }
                }
            }

            item {
                ScreenCard("Desempenho") {
                    val generation = state.generation
                    ChoiceField(
                        label = "Processamento",
                        value = generation.computeBackendOptions.getOrNull(generation.computeBackendIndex).orEmpty(),
                        options = generation.computeBackendOptions,
                        onSelected = {
                            onAction(LocalModelsAction.SelectOption(LocalModelOptionField.COMPUTE_BACKEND, it))
                        },
                    )
                    SupportingText(generation.computeBackendNote)
                    if (features.mtp) {
                        ChoiceField(
                            label = "Aceleração MTP",
                            value = generation.mtpOptions.getOrNull(generation.mtpIndex).orEmpty(),
                            options = generation.mtpOptions,
                            enabled = state.selectedInstalledModelId != null,
                            onSelected = {
                                onAction(LocalModelsAction.SelectOption(LocalModelOptionField.MTP_MODE, it))
                            },
                        )
                        if (generation.mtpStatus.isNotBlank()) SupportingText(generation.mtpStatus)
                    }
                    FilledTonalButton(
                        onClick = { onAction(LocalModelsAction.RunWarmup) },
                        enabled = state.selectedInstalledModelId != null,
                        modifier = Modifier.fillMaxWidth().testTag("test_model_now"),
                        shapes = ButtonDefaults.shapes(),
                    ) { Text("Testar o modelo") }
                    if (state.warmupResult.isNotBlank()) SupportingText(state.warmupResult)
                }
            }

            item {
                ScreenCard("Como o assistente responde") {
                    Text(
                        "Estas instruções vão para o modelo do celular. Respostas curtas primeiro deixam a fala mais rápida.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ModelTextField(
                        label = "Instruções do sistema",
                        value = state.generation.systemPrompt,
                        minLines = 4,
                        onValueChange = {
                            onAction(LocalModelsAction.UpdateText(LocalModelTextField.SYSTEM_PROMPT, it))
                        },
                    )
                    Button(
                        onClick = { onAction(LocalModelsAction.SaveGenerationSettings) },
                        enabled = state.selectedInstalledModelId != null,
                        modifier = Modifier.fillMaxWidth(),
                        shapes = ButtonDefaults.shapes(),
                    ) { Text("Salvar") }
                }
            }

            item {
                ExpandableCard(
                    title = "Modelos recomendados",
                    expanded = state.catalogExpanded,
                    onToggle = { onAction(LocalModelsAction.ToggleSection(LocalModelsSection.CATALOG)) },
                ) {
                    Text(
                        "Download a tested starter package or import your own GGUF / LiteRT-LM model.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val search = state.catalogSearch
                    if (search != null) {
                        OutlinedTextField(
                            value = search.query,
                            onValueChange = onCatalogSearchQueryChange,
                            label = { Text("Procurar modelo pelo nome") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("local_models_search"),
                        )
                    }
                    state.catalog.forEachIndexed { index, model ->
                        if (index > 0) HorizontalDivider()
                        CatalogModelRow(model, onAction)
                    }
                    if (search != null && search.query.isNotBlank()) {
                        if (state.catalog.isEmpty()) SupportingText("Nenhum modelo recomendado com \"${search.query.trim()}\".")
                        HorizontalDivider()
                        Text("Mais no Hugging Face", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        if (search.isSearching) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        if (search.status.isNotBlank()) SupportingText(search.status)
                        search.results.forEachIndexed { index, model ->
                            if (index > 0) HorizontalDivider()
                            CatalogModelRow(model, onAction)
                        }
                    }
                    ModelTextField(
                        label = "Token do Hugging Face (só para downloads restritos)",
                        value = state.generation.huggingFaceToken,
                        password = true,
                        onValueChange = {
                            onAction(LocalModelsAction.UpdateText(LocalModelTextField.HUGGING_FACE_TOKEN, it))
                        },
                    )
                }
            }

            // Gemini or another server is chosen in Ajustes, Quem responde (same setting); no second form here.

            if (features.studioBridge) item {
                ExpandableCard(
                    title = "Model Studio",
                    subtitle = "Usar um modelo rodando em outro aparelho seu",
                    expanded = state.studioBridgeExpanded,
                    onToggle = { onAction(LocalModelsAction.ToggleSection(LocalModelsSection.STUDIO_BRIDGE)) },
                ) {
                    val studio = state.studioBridge
                    ToggleRow(
                        label = "Ligar o Studio Bridge",
                        checked = studio.enabled,
                        onCheckedChange = {
                            onAction(LocalModelsAction.SetToggle(LocalModelToggleField.STUDIO_BRIDGE_ENABLED, it))
                        },
                    )
                    ModelTextField(
                        label = "Chave do Studio",
                        value = studio.apiKey,
                        password = true,
                        onValueChange = {
                            onAction(LocalModelsAction.UpdateText(LocalModelTextField.STUDIO_BRIDGE_API_KEY, it))
                        },
                    )
                    ActionRow(
                        primaryLabel = "Salvar e conectar",
                        onPrimary = { onAction(LocalModelsAction.SaveStudioBridge) },
                        secondaryLabel = "Ajuda com a chave",
                        onSecondary = { onAction(LocalModelsAction.ShowStudioBridgeApiKeyHelp) },
                    )
                    if (studio.status.isNotBlank()) SupportingText(studio.status)
                }
            }

            if (features.advancedOptions) item {
                ExpandableCard(
                    title = "Opções avançadas",
                    subtitle = "Motor, contexto e amostragem",
                    expanded = state.generationSettingsExpanded,
                    onToggle = { onAction(LocalModelsAction.ToggleSection(LocalModelsSection.GENERATION_SETTINGS)) },
                ) {
                    val generation = state.generation
                    if (features.runtimeTuning) {
                        ChoiceField(
                            label = "Motor",
                            value = generation.runtimeOptions.getOrNull(generation.runtimeIndex).orEmpty(),
                            options = generation.runtimeOptions,
                            onSelected = {
                                onAction(LocalModelsAction.SelectOption(LocalModelOptionField.RUNTIME, it))
                            },
                        )
                        SupportingText(generation.runtimeNote)
                        ModelTextField(
                            label = "Núcleos da CPU",
                            value = generation.cpuThreads,
                            onValueChange = {
                                onAction(LocalModelsAction.UpdateText(LocalModelTextField.CPU_THREADS, it))
                            },
                        )
                        ModelTextField(
                            label = "Camadas na GPU (-1 = automático)",
                            value = generation.gpuLayers,
                            enabled = generation.gpuLayersEnabled,
                            onValueChange = {
                                onAction(LocalModelsAction.UpdateText(LocalModelTextField.GPU_LAYERS, it))
                            },
                        )
                    }
                    ModelTextField(label = "Temperatura", value = generation.temperature, onValueChange = {
                        onAction(LocalModelsAction.UpdateText(LocalModelTextField.TEMPERATURE, it))
                    })
                    ModelTextField(label = "Top P", value = generation.topP, onValueChange = {
                        onAction(LocalModelsAction.UpdateText(LocalModelTextField.TOP_P, it))
                    })
                    ModelTextField(label = "Top K", value = generation.topK, onValueChange = {
                        onAction(LocalModelsAction.UpdateText(LocalModelTextField.TOP_K, it))
                    })
                    ModelTextField(label = "Máximo de tokens na resposta", value = generation.maxTokens, onValueChange = {
                        onAction(LocalModelsAction.UpdateText(LocalModelTextField.MAX_TOKENS, it))
                    })
                    ModelTextField(label = "Penalidade de repetição", value = generation.repetitionPenalty, onValueChange = {
                        onAction(LocalModelsAction.UpdateText(LocalModelTextField.REPETITION_PENALTY, it))
                    })
                    ModelTextField(label = "Tamanho do contexto", value = generation.contextSize, onValueChange = {
                        onAction(LocalModelsAction.UpdateText(LocalModelTextField.CONTEXT_SIZE, it))
                    })
                    ModelTextField(label = "Semente (-1 = aleatória)", value = generation.seed, onValueChange = {
                        onAction(LocalModelsAction.UpdateText(LocalModelTextField.SEED, it))
                    })
                    if (features.runtimeTuning) {
                        ChoiceField(
                            label = "Modelo de prompt",
                            value = generation.templateOptions.getOrNull(generation.templateIndex).orEmpty(),
                            options = generation.templateOptions,
                            onSelected = {
                                onAction(LocalModelsAction.SelectOption(LocalModelOptionField.TEMPLATE, it))
                            },
                        )
                        ToggleRow(
                            label = "JSON estruturado (experimental)",
                            checked = generation.experimentalStructuredJson,
                            onCheckedChange = {
                                onAction(LocalModelsAction.SetToggle(LocalModelToggleField.EXPERIMENTAL_STRUCTURED_JSON, it))
                            },
                        )
                    }
                    OutlinedButton(
                        onClick = { onAction(LocalModelsAction.RemoveSelectedModel) },
                        enabled = state.selectedInstalledModelId != null,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shapes = ButtonDefaults.shapes(),
                    ) { Text("Apagar o modelo escolhido") }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    if (showUnsavedChangesDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedChangesDialog = false },
            icon = {
                DialogIconBadge {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null)
                }
            },
            title = { Text("Alterações não salvas") },
            text = { Text("Sair sem salvar as alterações?") },
            dismissButton = {
                TextButton(onClick = { showUnsavedChangesDialog = false }, shapes = ButtonDefaults.shapes()) { Text("Continuar editando") }
            },
            confirmButton = {
                TextButton(
                    onClick = { onAction(LocalModelsAction.DiscardChangesAndBack) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shapes = ButtonDefaults.shapes(),
                ) { Text("Descartar") }
            },
        )
    }
}

@Composable
private fun ScreenCard(
    title: String,
    hero: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (hero) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            contentColor = if (hero) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        ),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(modifier = Modifier.padding(if (hero) 24.dp else 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (hero) {
                Surface(
                    modifier = Modifier.size(52.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.padding(13.dp))
                }
            }
            Text(
                title,
                style = if (hero) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            content()
        }
    }
}

@Composable
private fun ExpandableCard(
    title: String,
    subtitle: String? = null,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
        colors = CardDefaults.cardColors(
            containerColor = if (expanded) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        ),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    subtitle?.let { SupportingText(it) }
                }
                Icon(
                    if (expanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
                    contentDescription = if (expanded) "Recolher" else "Expandir",
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()) + expandVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
                exit = fadeOut(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()) + shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
            ) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChoiceField(
    label: String,
    value: String,
    options: List<String>,
    enabled: Boolean = true,
    onSelected: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Surface(
            modifier = Modifier.fillMaxWidth().clickable(enabled = enabled) { expanded = !expanded },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(value.ifBlank { "Select" }, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.ExpandMore, contentDescription = null)
            }
        }
        AnimatedVisibility(
            visible = expanded && enabled,
            enter = fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()) + expandVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
            exit = fadeOut(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()) + shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
        ) {
            Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
                Column {
                    options.forEachIndexed { index, option ->
                        Text(
                            option,
                            modifier = Modifier.fillMaxWidth().clickable {
                                expanded = false
                                onSelected(index)
                            }.padding(16.dp),
                        )
                        if (index < options.lastIndex) HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelTextField(
    label: String,
    value: String,
    enabled: Boolean = true,
    password: Boolean = false,
    minLines: Int = 1,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        enabled = enabled,
        minLines = minLines,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ActionRow(
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit,
    enabled: Boolean = true,
    secondaryEnabled: Boolean = enabled,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onPrimary, enabled = enabled, modifier = Modifier.weight(1f), shapes = ButtonDefaults.shapes()) { Text(primaryLabel) }
        OutlinedButton(onClick = onSecondary, enabled = secondaryEnabled, modifier = Modifier.weight(1f), shapes = ButtonDefaults.shapes()) { Text(secondaryLabel) }
    }
}

@Composable
private fun SupportingText(text: String) {
    if (text.isBlank()) return
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun CatalogModelRow(model: LocalModelCatalogUiItem, onAction: (LocalModelsAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(model.title, style = MaterialTheme.typography.titleSmall)
        SupportingText(model.details)
        SupportingText(model.status)
        ActionRow(
            primaryLabel = model.downloadLabel,
            onPrimary = { onAction(LocalModelsAction.DownloadCatalogModel(model.id)) },
            secondaryLabel = "Detalhes",
            onSecondary = { onAction(LocalModelsAction.ShowCatalogModelInfo(model.id)) },
            enabled = model.canDownload,
            secondaryEnabled = true,
        )
    }
}

@Composable
private fun DownloadProgressCard(state: LocalModelDownloadUiState, onAction: (LocalModelsAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Text(state.message.ifBlank { "Download do modelo" }, style = MaterialTheme.typography.bodyMedium)
        if (state.isInFlight) {
            val progress = state.progressPercent
            CyanBridgeTransferProgress(progress = progress?.let { it / 100f })
            TextButton(
                onClick = { onAction(LocalModelsAction.CancelDownload) },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                shapes = ButtonDefaults.shapes(),
            ) { Text("Cancelar download") }
        }
    }
}

@Composable
private fun DialogIconBadge(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.size(48.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.large,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}
