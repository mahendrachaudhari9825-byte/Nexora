package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.workshop.AndroidWorkspaceManager
import com.example.data.workshop.FileCheckpoint
import com.example.data.workshop.GradleAuditResult
import com.example.data.workshop.GradleDependency
import com.example.data.workshop.GradleSdkConfig
import com.example.data.workshop.WorkshopTemplate
import com.example.ui.components.NeoButton
import com.example.ui.theme.GoogleBlue
import com.example.ui.theme.GoogleGreen
import com.example.ui.theme.GoogleRed
import com.example.ui.theme.GoogleYellow
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.RefHairlineDark
import com.example.ui.theme.RefHairlineLight
import com.example.ui.theme.RefLavenderCardDark
import com.example.ui.theme.RefLavenderCardLight
import com.example.ui.theme.RefMintCardDark
import com.example.ui.theme.RefMintCardLight
import com.example.ui.theme.RefPeachCardDark
import com.example.ui.theme.RefPeachCardLight
import com.example.ui.theme.RefSkyCardDark
import com.example.ui.theme.RefSkyCardLight
import com.example.ui.theme.SpaceGroteskFontFamily
import java.util.Locale

data class DependencyPreset(
    val label: String,
    val config: String,
    val coordinate: String
)

private val commonGradlePresets = listOf(
    DependencyPreset("Coroutines", "implementation", "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0"),
    DependencyPreset("Navigation", "implementation", "androidx.navigation:navigation-compose:2.8.5"),
    DependencyPreset("Retrofit", "implementation", "com.squareup.retrofit2:retrofit:2.11.0"),
    DependencyPreset("OkHttp", "implementation", "com.squareup.okhttp3:okhttp:4.12.0"),
    DependencyPreset("Coil Compose", "implementation", "io.coil-kt:coil-compose:2.7.0"),
    DependencyPreset("Serialization", "implementation", "org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3"),
    DependencyPreset("Lifecycle VM", "implementation", "androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7"),
    DependencyPreset("DataStore", "implementation", "androidx.datastore:datastore-preferences:1.1.1")
)

private fun templateVisual(template: WorkshopTemplate, isDark: Boolean): Pair<ImageVector, Color> = when (template) {
    WorkshopTemplate.COMPOSE_M3 -> Icons.Rounded.ViewQuilt to if (isDark) RefSkyCardDark else RefSkyCardLight
    WorkshopTemplate.EMPTY_COMPOSE -> Icons.Rounded.Code to if (isDark) RefPeachCardDark else RefPeachCardLight
    WorkshopTemplate.NAVIGATION -> Icons.Rounded.Navigation to if (isDark) RefMintCardDark else RefMintCardLight
    WorkshopTemplate.AI_POWERED -> Icons.Rounded.AutoAwesome to if (isDark) RefLavenderCardDark else RefLavenderCardLight
    WorkshopTemplate.XML_ACTIVITY -> Icons.Rounded.Layers to if (isDark) RefPeachCardDark else RefPeachCardLight
    WorkshopTemplate.GAME_CANVAS -> Icons.Rounded.SportsEsports to if (isDark) RefMintCardDark else RefMintCardLight
    WorkshopTemplate.MULTI_MODULE -> Icons.Rounded.Tune to if (isDark) RefSkyCardDark else RefSkyCardLight
    WorkshopTemplate.NDK_CPP -> Icons.Rounded.Memory to if (isDark) RefLavenderCardDark else RefLavenderCardLight
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkshopCreationWizardSheet(
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        packageName: String,
        language: String,
        minSdk: Int,
        targetSdk: Int,
        template: WorkshopTemplate,
        includeUnitTests: Boolean,
        includeCiWorkflow: Boolean
    ) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var step by remember { mutableIntStateOf(0) }
    var selectedTemplate by remember { mutableStateOf(WorkshopTemplate.COMPOSE_M3) }
    var appName by remember { mutableStateOf("StarterApp") }
    var packageTouched by remember { mutableStateOf(false) }
    var packageName by remember { mutableStateOf("com.example.starterapp") }
    var language by remember { mutableStateOf("Kotlin") }
    var minSdk by remember { mutableIntStateOf(24) }
    var targetSdk by remember { mutableIntStateOf(35) }
    var includeUnitTests by remember { mutableStateOf(true) }
    var includeCiWorkflow by remember { mutableStateOf(true) }

    val nameError = AndroidWorkspaceManager.validateProjectName(appName)
    val pkgError = AndroidWorkspaceManager.validatePackageName(packageName)

    val stepTitles = listOf("Template", "Identity", "Build & SDK")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header + progress dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "New Android Project",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = colors.ink
                    )
                    Text(
                        "Step ${step + 1} of 3 · ${stepTitles[step]}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mute
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    stepTitles.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (idx == step) 22.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        idx == step -> GoogleBlue
                                        idx < step -> GoogleGreen
                                        else -> hairline
                                    }
                                )
                        )
                    }
                }
            }

            HorizontalDivider(color = hairline)

            when (step) {
                0 -> {
                    Text(
                        "Choose a real Gradle starter layout:",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mute
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WorkshopTemplate.entries.forEach { tpl ->
                            val selected = selectedTemplate == tpl
                            val (icon, tintBg) = templateVisual(tpl, colors.isDark)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) tintBg else colors.bg)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) GoogleBlue else hairline,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        selectedTemplate = tpl
                                        if (tpl == WorkshopTemplate.NDK_CPP) language = "Kotlin"
                                    }
                                    .padding(14.dp)
                                    .testTag("wizard_template_${tpl.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.card)
                                        .border(1.dp, hairline, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = if (selected) GoogleBlue else colors.ink, modifier = Modifier.size(19.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        tpl.displayName,
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = colors.ink
                                    )
                                    Text(
                                        tpl.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.mute,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (tpl.supportsCompose) "Compose" else "XML",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = if (selected) GoogleBlue else colors.mute
                                )
                            }
                        }
                    }
                }

                1 -> {
                    OutlinedTextField(
                        value = appName,
                        onValueChange = { raw ->
                            appName = raw
                            if (!packageTouched) {
                                val slug = raw.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "")
                                if (slug.isNotEmpty()) packageName = "com.example.$slug"
                            }
                        },
                        label = { Text("App Name") },
                        isError = nameError != null,
                        supportingText = { Text(nameError ?: "Displayed on launcher and settings.gradle.kts") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wizard_app_name_input")
                    )

                    OutlinedTextField(
                        value = packageName,
                        onValueChange = {
                            packageTouched = true
                            packageName = it.lowercase(Locale.ROOT)
                        },
                        label = { Text("Package Name / Application ID") },
                        isError = pkgError != null,
                        supportingText = { Text(pkgError ?: "Used for namespace, applicationId & source folders") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wizard_package_name_input")
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.bg)
                            .border(1.dp, hairline, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Selected Template", style = MaterialTheme.typography.labelSmall, color = colors.mute)
                        Text(selectedTemplate.displayName, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.ink)
                        Text(
                            "Entry path: app/src/main/${if (language == "Java") "java" else "kotlin"}/${packageName.replace('.', '/')}/MainActivity.${if (language == "Java") "java" else "kt"}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = colors.mute
                        )
                    }
                }

                2 -> {
                    // Language picker
                    Text("Source Language", style = MaterialTheme.typography.labelMedium, color = colors.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Kotlin", "Java").forEach { lang ->
                            val selected = language == lang
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) colors.ink else colors.bg)
                                    .border(1.dp, if (selected) colors.ink else hairline, RoundedCornerShape(12.dp))
                                    .clickable { language = lang }
                                    .testTag("wizard_lang_${lang.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    lang,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = if (selected) colors.card else colors.ink
                                )
                            }
                        }
                    }
                    if (language == "Java" && selectedTemplate.supportsCompose) {
                        Text(
                            "Java projects scaffold an AppCompat XML activity with valid Java source code.",
                            style = MaterialTheme.typography.bodySmall,
                            color = GoogleYellow
                        )
                    }

                    // SDK selectors
                    Text("Minimum SDK", style = MaterialTheme.typography.labelMedium, color = colors.ink)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(21 to "API 21", 24 to "API 24", 26 to "API 26", 28 to "API 28", 30 to "API 30").forEach { (sdk, label) ->
                            val selected = minSdk == sdk
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) GoogleBlue else colors.bg)
                                    .border(1.dp, if (selected) GoogleBlue else hairline, RoundedCornerShape(10.dp))
                                    .clickable { minSdk = sdk }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = if (selected) Color.White else colors.ink)
                            }
                        }
                    }

                    Text("Target & Compile SDK", style = MaterialTheme.typography.labelMedium, color = colors.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(34 to "API 34", 35 to "API 35", 36 to "API 36").forEach { (sdk, label) ->
                            val selected = targetSdk == sdk
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) GoogleBlue else colors.bg)
                                    .border(1.dp, if (selected) GoogleBlue else hairline, RoundedCornerShape(10.dp))
                                    .clickable { targetSdk = sdk },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = if (selected) Color.White else colors.ink)
                            }
                        }
                    }

                    // Toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Include JUnit unit tests", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            Text("Adds ExampleUnitTest and junit:4.13.2", style = MaterialTheme.typography.bodySmall, color = colors.mute)
                        }
                        Switch(checked = includeUnitTests, onCheckedChange = { includeUnitTests = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Add GitHub Actions CI", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            Text("Generates .github/workflows/android.yml", style = MaterialTheme.typography.bodySmall, color = colors.mute)
                        }
                        Switch(checked = includeCiWorkflow, onCheckedChange = { includeCiWorkflow = it })
                    }

                    // Summary box
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.bg)
                            .border(1.dp, hairline, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("Scaffold Summary", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = colors.ink)
                        Text(
                            "$appName ($packageName) · $language · API $minSdk–$targetSdk",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = colors.mute
                        )
                        Text(
                            buildString {
                                append("settings.gradle.kts, build.gradle.kts, app/build.gradle.kts, Manifest, gradle.properties")
                                if (selectedTemplate == WorkshopTemplate.MULTI_MODULE) append(", :core, :data")
                                if (selectedTemplate == WorkshopTemplate.NDK_CPP) append(", CMakeLists.txt, native-lib.cpp")
                                if (includeUnitTests) append(", ExampleUnitTest")
                                if (includeCiWorkflow) append(", android.yml CI")
                            },
                            fontSize = 11.sp,
                            color = colors.mute
                        )
                    }
                }
            }

            HorizontalDivider(color = hairline)

            // Navigation footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    NeoButton(
                        text = "Back",
                        onClick = { step-- },
                        containerColor = colors.bg,
                        contentColor = colors.ink,
                        shadowOffset = 0.dp,
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = colors.ink, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    NeoButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        containerColor = colors.bg,
                        contentColor = colors.ink,
                        shadowOffset = 0.dp,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (step < 2) {
                    val canAdvance = step == 0 || (nameError == null && pkgError == null)
                    NeoButton(
                        text = "Next",
                        onClick = { if (canAdvance) step++ },
                        containerColor = if (canAdvance) colors.ink else colors.mute.copy(alpha = 0.3f),
                        contentColor = colors.card,
                        shadowOffset = 0.dp,
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colors.card, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f),
                        testTag = "wizard_next_button"
                    )
                } else {
                    NeoButton(
                        text = "Create Project",
                        onClick = {
                            if (nameError == null && pkgError == null) {
                                onCreate(
                                    appName.trim(),
                                    packageName.trim(),
                                    language,
                                    minSdk,
                                    targetSdk,
                                    selectedTemplate,
                                    includeUnitTests,
                                    includeCiWorkflow
                                )
                            }
                        },
                        containerColor = colors.ink,
                        contentColor = colors.card,
                        shadowOffset = 0.dp,
                        leadingIcon = { Icon(Icons.Rounded.Add, null, tint = colors.card, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f),
                        testTag = "wizard_create_button"
                    )
                }
            }
        }
    }
}

@Composable
fun GradleBuildPanel(
    sdkConfig: GradleSdkConfig,
    dependencies: List<GradleDependency>,
    auditResult: GradleAuditResult?,
    onUpdateSdk: (minSdk: Int, targetSdk: Int, compileSdk: Int) -> Unit,
    onAddDependency: (config: String, coordinate: String) -> String?,
    onRemoveDependency: (coordinate: String) -> Unit,
    onRunTask: (taskName: String) -> Unit,
    onGenerateCi: () -> Unit,
    onExportZip: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight
    val consoleBg = if (colors.isDark) Color(0xFF0C0F14) else Color(0xFF151821)

    var customCoord by remember { mutableStateOf("") }
    var customError by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // SDK Configuration Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.card)
                .border(1.dp, hairline, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Gradle SDK Config",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = colors.ink
                    )
                    Text(
                        "${sdkConfig.namespace} · Compose ${if (sdkConfig.composeEnabled) "ON" else "OFF"}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = colors.mute
                    )
                }
                Icon(Icons.Rounded.Build, contentDescription = null, tint = GoogleBlue, modifier = Modifier.size(18.dp))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SdkStepperChip(
                    label = "minSdk",
                    value = sdkConfig.minSdk,
                    onMinus = { onUpdateSdk((sdkConfig.minSdk - 1).coerceAtLeast(21), sdkConfig.targetSdk, sdkConfig.compileSdk) },
                    onPlus = { onUpdateSdk((sdkConfig.minSdk + 1).coerceAtMost(sdkConfig.targetSdk), sdkConfig.targetSdk, sdkConfig.compileSdk) },
                    modifier = Modifier.weight(1f)
                )
                SdkStepperChip(
                    label = "targetSdk",
                    value = sdkConfig.targetSdk,
                    onMinus = { onUpdateSdk(sdkConfig.minSdk, (sdkConfig.targetSdk - 1).coerceAtLeast(sdkConfig.minSdk), sdkConfig.compileSdk) },
                    onPlus = {
                        val next = (sdkConfig.targetSdk + 1).coerceAtMost(36)
                        onUpdateSdk(sdkConfig.minSdk, next, maxOf(sdkConfig.compileSdk, next))
                    },
                    modifier = Modifier.weight(1f)
                )
                SdkStepperChip(
                    label = "compileSdk",
                    value = sdkConfig.compileSdk,
                    onMinus = { onUpdateSdk(sdkConfig.minSdk, sdkConfig.targetSdk, (sdkConfig.compileSdk - 1).coerceAtLeast(sdkConfig.targetSdk)) },
                    onPlus = { onUpdateSdk(sdkConfig.minSdk, sdkConfig.targetSdk, (sdkConfig.compileSdk + 1).coerceAtMost(36)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Gradle Audit Tasks & Console
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.card)
                .border(1.dp, hairline, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Build Verification Tasks",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = colors.ink
            )
            Text(
                "Runs real static checks across Gradle scripts, manifests, XML, and source files. Full APK/AAB bytecode compilation runs in Android Studio or GitHub Actions CI.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mute
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GradleTaskButton("assembleDebug", Icons.Rounded.PlayArrow, Modifier.weight(1f)) { onRunTask("assembleDebug") }
                GradleTaskButton("testDebug", Icons.Rounded.Science, Modifier.weight(1f)) { onRunTask("testDebugUnitTest") }
                GradleTaskButton("lintDebug", Icons.Rounded.Verified, Modifier.weight(1f)) { onRunTask("lintDebug") }
            }

            if (auditResult != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            if (auditResult.succeeded) Icons.Outlined.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (auditResult.succeeded) GoogleGreen else GoogleRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            ":${auditResult.taskName} · ${if (auditResult.succeeded) "PASSED" else "FAILED"}",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = if (auditResult.succeeded) GoogleGreen else GoogleRed
                        )
                    }
                    Text(
                        "${auditResult.errorCount} err · ${auditResult.warningCount} warn · ${auditResult.durationMs}ms",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = colors.mute
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(consoleBg)
                        .horizontalScroll(rememberScrollState())
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    auditResult.logLines.forEach { line ->
                        val lineColor = when {
                            line.contains("FAILED") || line.contains("[ERROR]") -> Color(0xFFF28B82)
                            line.contains("PASSED") -> Color(0xFF6DD58C)
                            line.contains("[WARN]") -> Color(0xFFFCD663)
                            else -> Color(0xFFD6DBE6)
                        }
                        Text(line, fontFamily = FontFamily.Monospace, fontSize = 10.5.sp, color = lineColor)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeoButton(
                    text = "Add CI Workflow",
                    onClick = onGenerateCi,
                    containerColor = colors.bg,
                    contentColor = colors.ink,
                    shadowOffset = 0.dp,
                    modifier = Modifier.weight(1f),
                    testTag = "gradle_generate_ci_button"
                )
                NeoButton(
                    text = "Export ZIP",
                    onClick = onExportZip,
                    containerColor = colors.ink,
                    contentColor = colors.card,
                    shadowOffset = 0.dp,
                    leadingIcon = { Icon(Icons.Rounded.FolderZip, null, tint = colors.card, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f),
                    testTag = "gradle_export_zip_button"
                )
            }
        }

        // Dependencies Manager Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.card)
                .border(1.dp, hairline, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Dependencies (${dependencies.size})",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = colors.ink
            )

            // Quick add presets
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                commonGradlePresets.forEach { preset ->
                    val alreadyAdded = dependencies.any { it.artifact == preset.coordinate.split(':').getOrNull(1) }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (alreadyAdded) GoogleGreen.copy(alpha = 0.12f) else colors.bg)
                            .border(1.dp, if (alreadyAdded) GoogleGreen.copy(alpha = 0.4f) else hairline, RoundedCornerShape(999.dp))
                            .clickable(enabled = !alreadyAdded) {
                                customError = onAddDependency(preset.config, preset.coordinate)
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (alreadyAdded) "✓ ${preset.label}" else "+ ${preset.label}",
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (alreadyAdded) GoogleGreen else colors.ink
                        )
                    }
                }
            }

            // Custom coordinate input
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                OutlinedTextField(
                    value = customCoord,
                    onValueChange = {
                        customCoord = it
                        customError = null
                    },
                    placeholder = { Text("group:artifact:version", fontSize = 12.sp) },
                    isError = customError != null,
                    supportingText = customError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gradle_custom_dep_input")
                )
                IconButton(
                    onClick = {
                        val err = onAddDependency("implementation", customCoord)
                        if (err == null) {
                            customCoord = ""
                            customError = null
                        } else {
                            customError = err
                        }
                    },
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.ink)
                        .testTag("gradle_add_dep_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add dependency", tint = colors.card)
                }
            }

            HorizontalDivider(color = hairline)

            if (dependencies.isEmpty()) {
                Text("No dependencies parsed in app/build.gradle.kts.", style = MaterialTheme.typography.bodySmall, color = colors.mute)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dependencies.forEach { dep ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.bg)
                                .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    dep.artifact,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${dep.configuration} · ${dep.group}:${dep.version}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = colors.mute,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onRemoveDependency(dep.coordinate) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "Remove ${dep.artifact}",
                                    tint = colors.mute,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SdkStepperChip(
    label: String,
    value: Int,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.bg)
            .border(1.dp, hairline, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontFamily = SpaceGroteskFontFamily, fontSize = 10.sp, color = colors.mute)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMinus),
                contentAlignment = Alignment.Center
            ) {
                Text("−", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colors.ink)
            }
            Text(
                "$value",
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPlus),
                contentAlignment = Alignment.Center
            ) {
                Text("+", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.ink)
            }
        }
    }
}

@Composable
private fun GradleTaskButton(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.bg)
            .border(1.dp, hairline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp)
            .testTag("gradle_task_$label"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = GoogleBlue, modifier = Modifier.size(16.dp))
        Text(
            label,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WorkshopDiffPanel(
    checkpoint: FileCheckpoint?,
    currentText: String,
    onRestore: (FileCheckpoint) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(1.dp, hairline, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Checkpoint Diff",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = colors.ink
                )
                Text(
                    checkpoint?.label ?: "Save a file edit to record automatic checkpoints.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mute
                )
            }
            if (checkpoint != null) {
                TextButton(
                    onClick = { onRestore(checkpoint) },
                    modifier = Modifier.testTag("workshop_restore_checkpoint")
                ) {
                    Text("Restore")
                }
            }
        }

        HorizontalDivider(color = hairline)

        if (checkpoint == null) {
            Text(
                "No saved checkpoint for this file yet.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mute
            )
        } else {
            val diffLines = remember(checkpoint.content, currentText) {
                AndroidWorkspaceManager.computeSimpleDiff(checkpoint.content, currentText)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .horizontalScroll(rememberScrollState())
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                diffLines.forEach { (prefix, line) ->
                    val bg = when (prefix) {
                        "+" -> GoogleGreen.copy(alpha = if (colors.isDark) 0.16f else 0.11f)
                        "-" -> GoogleRed.copy(alpha = if (colors.isDark) 0.16f else 0.10f)
                        else -> Color.Transparent
                    }
                    val fg = when (prefix) {
                        "+" -> GoogleGreen
                        "-" -> GoogleRed
                        else -> colors.mute
                    }
                    Text(
                        text = "$prefix  $line",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = fg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bg)
                            .padding(horizontal = 8.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}
