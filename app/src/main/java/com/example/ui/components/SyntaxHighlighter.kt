package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.theme.StudioChampagne
import com.example.ui.theme.StudioElectricBlue
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioPeriwinkle
import com.example.ui.theme.StudioRose

private val codeKeywords = setOf(
    "package", "import", "class", "data", "object", "fun", "val", "var", "override",
    "private", "public", "internal", "protected", "return", "if", "else", "when", "for",
    "while", "do", "true", "false", "null", "try", "catch", "finally", "suspend", "enum",
    "sealed", "interface", "companion", "this", "super", "in", "is", "as", "by", "init",
    "lateinit", "const", "typealias", "expect", "actual",
    "extends", "implements", "new", "static", "final", "void", "boolean", "int", "long",
    "float", "double", "throws", "throw", "switch", "case", "break", "continue",
    "remember", "mutableStateOf", "mutableIntStateOf", "mutableFloatStateOf", "Composable",
    "plugins", "dependencies", "implementation", "testImplementation", "androidTestImplementation",
    "debugImplementation", "android", "defaultConfig", "buildFeatures", "buildTypes",
    "namespace", "compileSdk", "minSdk", "targetSdk", "applicationId", "versionCode", "versionName",
    "externalNativeBuild", "cmake", "include", "project", "rootProject", "pluginManagement",
    "dependencyResolutionManagement", "repositories",
    "extern", "auto", "struct", "std", "string"
)

private val yamlKeys = setOf(
    "name", "on", "push", "pull_request", "workflow_dispatch", "branches", "jobs",
    "runs-on", "steps", "uses", "with", "run", "path", "java-version", "distribution",
    "permissions", "contents", "env"
)

/**
 * Refined obsidian/ivory syntax palette (Cursor / Linear inspired).
 * Strictly preserves exact character count for VisualTransformation Identity offset mapping.
 */
fun highlightSourceCode(
    source: String,
    extension: String,
    isDark: Boolean
): AnnotatedString {
    val keywordColor = if (isDark) StudioPeriwinkle else StudioIndigo
    val stringColor = if (isDark) StudioEmerald else Color(0xFF1F7A4D)
    val commentColor = if (isDark) Color(0xFF636370) else Color(0xFF8A8A99)
    val annotationColor = if (isDark) StudioChampagne else Color(0xFF9F7122)
    val tagColor = if (isDark) StudioRose else Color(0xFFB9404A)
    val numberColor = if (isDark) Color(0xFF7CA5FF) else StudioElectricBlue
    val attrColor = if (isDark) Color(0xFF9BB4FF) else StudioElectricBlue

    return buildAnnotatedString {
        append(source)
        val ext = extension.lowercase()

        when (ext) {
            "xml", "html" -> {
                Regex("\\b[a-zA-Z_][a-zA-Z0-9_:.-]*(?=\\s*=)").findAll(source).forEach { m ->
                    addStyle(SpanStyle(color = attrColor), m.range.first, m.range.last + 1)
                }
                Regex("</?[a-zA-Z0-9_:.-]+|/?>").findAll(source).forEach { m ->
                    addStyle(SpanStyle(color = tagColor, fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
                }
                Regex("\"[^\"]*\"").findAll(source).forEach { m ->
                    addStyle(SpanStyle(color = stringColor), m.range.first, m.range.last + 1)
                }
                Regex("<!--[\\s\\S]*?-->").findAll(source).forEach { m ->
                    addStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic), m.range.first, m.range.last + 1)
                }
            }

            "yml", "yaml", "properties", "txt", "pro" -> {
                Regex("^\\s*[a-zA-Z0-9_.-]+(?=\\s*[:=])", RegexOption.MULTILINE).findAll(source).forEach { m ->
                    val token = m.value.trim()
                    val c = if (token in yamlKeys) keywordColor else attrColor
                    addStyle(SpanStyle(color = c, fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
                }
                Regex("\"([^\"\\\\]|\\\\.)*\"|'[^']*'").findAll(source).forEach { m ->
                    addStyle(SpanStyle(color = stringColor), m.range.first, m.range.last + 1)
                }
                Regex("\\b\\d+(\\.\\d+)*\\b").findAll(source).forEach { m ->
                    addStyle(SpanStyle(color = numberColor), m.range.first, m.range.last + 1)
                }
                Regex("#[^\\n]*").findAll(source).forEach { m ->
                    addStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic), m.range.first, m.range.last + 1)
                }
            }

            else -> {
                Regex("\\b[a-zA-Z_][a-zA-Z0-9_]*\\b").findAll(source).forEach { m ->
                    if (m.value in codeKeywords) {
                        addStyle(SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
                    }
                }
                Regex("\\b(?:0x[0-9a-fA-F_]+|\\d+(?:\\.\\d+)?[fFL]?)\\b").findAll(source).forEach { m ->
                    addStyle(SpanStyle(color = numberColor), m.range.first, m.range.last + 1)
                }
                Regex("@[a-zA-Z_][a-zA-Z0-9_]*").findAll(source).forEach { m ->
                    addStyle(SpanStyle(color = annotationColor, fontWeight = FontWeight.Medium), m.range.first, m.range.last + 1)
                }
                Regex("\"\"\"[\\s\\S]*?\"\"\"|\"([^\"\\\\\\n]|\\\\.)*\"|'([^'\\\\\\n]|\\\\.)*'").findAll(source).forEach { m ->
                    addStyle(SpanStyle(color = stringColor), m.range.first, m.range.last + 1)
                }
                if (ext == "cpp" || ext == "c" || ext == "h") {
                    Regex("^\\s*#[a-zA-Z]+", RegexOption.MULTILINE).findAll(source).forEach { m ->
                        addStyle(SpanStyle(color = annotationColor, fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
                    }
                }
                Regex("/\\*[\\s\\S]*?\\*/").findAll(source).forEach { m ->
                    addStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic), m.range.first, m.range.last + 1)
                }
                Regex("//[^\\n]*").findAll(source).forEach { m ->
                    addStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic), m.range.first, m.range.last + 1)
                }
            }
        }
    }
}
