package com.example.data.workshop

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

enum class WorkshopTemplate(
    val displayName: String,
    val description: String,
    val defaultLanguage: String,
    val supportsCompose: Boolean
) {
    COMPOSE_M3("Material 3 Compose", "Modern Jetpack Compose + Material 3 template", "Kotlin", true),
    EMPTY_COMPOSE("Empty Compose", "Minimal single-activity Compose starter", "Kotlin", true),
    NAVIGATION("Navigation App", "Multi-screen Navigation Compose template", "Kotlin", true),
    AI_POWERED("AI-Powered Android", "Compose app pre-wired with prompt repository", "Kotlin", true),
    XML_ACTIVITY("Activity + XML", "Traditional View/XML AppCompat project", "Kotlin", false),
    GAME_CANVAS("Game Canvas", "60fps game loop on Compose Canvas", "Kotlin", true),
    MULTI_MODULE("Multi-Module", "app + core + data modular Gradle layout", "Kotlin", true),
    NDK_CPP("Android NDK (C++)", "Native C++ JNI bridge + CMakeLists.txt", "C++", true)
}

data class WorkshopProjectMeta(
    val id: String,
    val name: String,
    val packageName: String,
    val language: String,
    val minSdk: Int,
    val targetSdk: Int,
    val template: String,
    val fileCount: Int,
    val totalBytes: Long,
    val lastModifiedMs: Long
)

data class WorkshopFileNode(
    val relativePath: String,
    val name: String,
    val isDirectory: Boolean,
    val depth: Int,
    val sizeBytes: Long
)

data class DiagnosticIssue(
    val filePath: String,
    val line: Int,
    val severity: String, // "ERROR" | "WARN" | "INFO"
    val message: String
)

data class FileCheckpoint(
    val id: String,
    val relativePath: String,
    val label: String,
    val timestampMs: Long,
    val content: String
)

data class GradleDependency(
    val configuration: String,
    val coordinate: String,
    val group: String,
    val artifact: String,
    val version: String
)

data class GradleSdkConfig(
    val namespace: String,
    val compileSdk: Int,
    val minSdk: Int,
    val targetSdk: Int,
    val composeEnabled: Boolean
)

data class GradleAuditResult(
    val taskName: String,
    val succeeded: Boolean,
    val errorCount: Int,
    val warningCount: Int,
    val durationMs: Long,
    val logLines: List<String>,
    val diagnostics: List<DiagnosticIssue>
)

/**
 * Real disk-backed Android Workshop project store under app-private internal filesDir.
 * Every project creation, edit, folder, rename, duplicate, delete, checkpoint, Gradle config update,
 * static audit check, CI workflow generation, and ZIP export operates directly on real files.
 */
@Singleton
class AndroidWorkspaceManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val rootDir: File
        get() = File(context.filesDir, "nexora_projects").apply { mkdirs() }

    private val checkpoints = mutableMapOf<String, MutableList<FileCheckpoint>>()

    fun listProjects(): List<WorkshopProjectMeta> {
        ensureDefaultProjectExists()
        return rootDir.listFiles()
            ?.filter { it.isDirectory }
            ?.sortedByDescending { it.lastModified() }
            ?.map { readMeta(it) }
            .orEmpty()
    }

    private fun ensureDefaultProjectExists() {
        val dirs = rootDir.listFiles()?.filter { it.isDirectory }.orEmpty()
        if (dirs.isEmpty()) {
            createProject(
                name = "NexoraStarter",
                packageName = "com.example.nexorastarter",
                language = "Kotlin",
                minSdk = 24,
                targetSdk = 35,
                template = WorkshopTemplate.COMPOSE_M3,
                includeCiWorkflow = true
            )
        }
    }

    fun createProject(
        name: String,
        packageName: String,
        language: String = "Kotlin",
        minSdk: Int = 24,
        targetSdk: Int = 35,
        template: WorkshopTemplate = WorkshopTemplate.COMPOSE_M3,
        includeUnitTests: Boolean = true,
        includeCiWorkflow: Boolean = false
    ): WorkshopProjectMeta {
        val safeName = name.trim().replace(Regex("[^a-zA-Z0-9_ -]"), "").take(48).ifBlank { "NewAndroidApp" }
        val baseSlug = safeName.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "app" }
        val safeId = "${baseSlug}_${System.currentTimeMillis() % 100000L}"
        val fallbackPkg = "com.example.${baseSlug.replace("_", "")}"
        val normalizedPkg = packageName.trim().lowercase(Locale.ROOT)
        val safePkg = if (validatePackageName(normalizedPkg) == null) normalizedPkg else fallbackPkg
        val pkgPath = safePkg.replace('.', '/')
        val effectiveLanguage = if (language == "Java" && template.supportsCompose) "Java" else language
        val useCompose = template.supportsCompose && effectiveLanguage != "Java"
        val boundedMinSdk = minSdk.coerceIn(21, 34)
        val boundedTargetSdk = targetSdk.coerceIn(maxOf(boundedMinSdk, 28), 36)

        val projDir = File(rootDir, safeId).apply { mkdirs() }

        // Save metadata marker
        writeRel(
            projDir,
            ".nexora_meta.properties",
            """
            name=$safeName
            packageName=$safePkg
            language=$effectiveLanguage
            minSdk=$boundedMinSdk
            targetSdk=$boundedTargetSdk
            template=${template.displayName}
            """.trimIndent()
        )

        // Root Gradle files
        val extraModules = if (template == WorkshopTemplate.MULTI_MODULE) "\ninclude(\":core\", \":data\")" else ""
        writeRel(
            projDir,
            "settings.gradle.kts",
            """
            pluginManagement {
                repositories { google(); mavenCentral(); gradlePluginPortal() }
            }
            dependencyResolutionManagement {
                repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
                repositories { google(); mavenCentral() }
            }
            rootProject.name = "$safeName"
            include(":app")$extraModules
            """.trimIndent()
        )

        writeRel(
            projDir,
            "build.gradle.kts",
            """
            plugins {
                id("com.android.application") version "8.7.3" apply false
                id("com.android.library") version "8.7.3" apply false
                id("org.jetbrains.kotlin.android") version "2.1.0" apply false
                id("org.jetbrains.kotlin.plugin.compose") version "2.1.0" apply false
            }
            """.trimIndent()
        )

        writeRel(
            projDir,
            "gradle.properties",
            """
            org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
            android.useAndroidX=true
            android.nonTransitiveRClass=true
            kotlin.code.style=official
            """.trimIndent()
        )

        writeRel(
            projDir,
            "app/proguard-rules.pro",
            """
            # Add project-specific ProGuard / R8 keep rules here.
            -keepattributes *Annotation*
            """.trimIndent()
        )

        val kotlinPluginLine = if (effectiveLanguage != "Java") "    id(\"org.jetbrains.kotlin.android\")\n" else ""
        val composePluginLine = if (useCompose) "    id(\"org.jetbrains.kotlin.plugin.compose\")\n" else ""
        val ndkBlock = if (template == WorkshopTemplate.NDK_CPP) {
            """

                externalNativeBuild {
                    cmake {
                        path = file("src/main/cpp/CMakeLists.txt")
                        version = "3.22.1"
                    }
                }
            """.trimIndent().prependIndent("    ")
        } else ""

        val extraDeps = buildString {
            if (useCompose) {
                appendLine("    implementation(platform(\"androidx.compose:compose-bom:2025.01.00\"))")
                appendLine("    implementation(\"androidx.activity:activity-compose:1.10.0\")")
                appendLine("    implementation(\"androidx.compose.material3:material3\")")
                appendLine("    implementation(\"androidx.compose.ui:ui\")")
                appendLine("    implementation(\"androidx.compose.ui:ui-tooling-preview\")")
            } else {
                appendLine("    implementation(\"androidx.appcompat:appcompat:1.7.0\")")
                appendLine("    implementation(\"com.google.android.material:material:1.12.0\")")
            }
            if (template == WorkshopTemplate.NAVIGATION && useCompose) {
                appendLine("    implementation(\"androidx.navigation:navigation-compose:2.8.5\")")
            }
            if (template == WorkshopTemplate.MULTI_MODULE) {
                appendLine("    implementation(project(\":core\"))")
                appendLine("    implementation(project(\":data\"))")
            }
        }.trimEnd()

        writeRel(
            projDir,
            "app/build.gradle.kts",
            buildString {
                appendLine("plugins {")
                appendLine("    id(\"com.android.application\")")
                append(kotlinPluginLine)
                append(composePluginLine)
                appendLine("}")
                appendLine()
                appendLine("android {")
                appendLine("    namespace = \"$safePkg\"")
                appendLine("    compileSdk = $boundedTargetSdk")
                appendLine()
                appendLine("    defaultConfig {")
                appendLine("        applicationId = \"$safePkg\"")
                appendLine("        minSdk = $boundedMinSdk")
                appendLine("        targetSdk = $boundedTargetSdk")
                appendLine("        versionCode = 1")
                appendLine("        versionName = \"1.0.0\"")
                appendLine("    }")
                appendLine("    buildFeatures {")
                appendLine("        compose = $useCompose")
                appendLine("    }")
                if (ndkBlock.isNotBlank()) appendLine(ndkBlock)
                appendLine("    compileOptions {")
                appendLine("        sourceCompatibility = JavaVersion.VERSION_17")
                appendLine("        targetCompatibility = JavaVersion.VERSION_17")
                appendLine("    }")
                appendLine("}")
                appendLine()
                appendLine("dependencies {")
                appendLine("    implementation(\"androidx.core:core-ktx:1.15.0\")")
                if (extraDeps.isNotBlank()) appendLine(extraDeps)
                if (includeUnitTests) {
                    appendLine("    testImplementation(\"junit:junit:4.13.2\")")
                }
                append("}")
            }
        )

        writeRel(
            projDir,
            "app/src/main/AndroidManifest.xml",
            """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <application
                    android:label="@string/app_name"
                    android:theme="@android:style/Theme.Material.Light.NoActionBar">
                    <activity
                        android:name=".MainActivity"
                        android:exported="true">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                    </activity>
                </application>
            </manifest>
            """.trimIndent()
        )

        writeRel(
            projDir,
            "app/src/main/res/values/strings.xml",
            """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <string name="app_name">$safeName</string>
            </resources>
            """.trimIndent()
        )

        // Entry source file (valid Java when Java is selected, valid Kotlin otherwise)
        val isJava = effectiveLanguage == "Java"
        val mainSourcePath = "app/src/main/${if (isJava) "java" else "kotlin"}/$pkgPath/MainActivity.${if (isJava) "java" else "kt"}"
        val mainCode = if (isJava) {
            """
            package $safePkg;

            import android.os.Bundle;
            import android.widget.Button;
            import android.widget.TextView;
            import androidx.appcompat.app.AppCompatActivity;

            public class MainActivity extends AppCompatActivity {
                private int count = 0;

                @Override
                protected void onCreate(Bundle savedInstanceState) {
                    super.onCreate(savedInstanceState);
                    setContentView(R.layout.activity_main);
                    TextView label = findViewById(R.id.title_label);
                    Button actionBtn = findViewById(R.id.action_button);
                    if (label != null) {
                        label.setText("$safeName");
                    }
                    if (actionBtn != null) {
                        actionBtn.setOnClickListener(v -> {
                            count++;
                            actionBtn.setText("Tapped " + count + " times");
                        });
                    }
                }
            }
            """.trimIndent()
        } else when (template) {
            WorkshopTemplate.XML_ACTIVITY -> """
                package $safePkg

                import android.os.Bundle
                import androidx.appcompat.app.AppCompatActivity

                class MainActivity : AppCompatActivity() {
                    override fun onCreate(savedInstanceState: Bundle?) {
                        super.onCreate(savedInstanceState)
                        setContentView(R.layout.activity_main)
                    }
                }
            """.trimIndent()

            WorkshopTemplate.NAVIGATION -> """
                package $safePkg

                import android.os.Bundle
                import androidx.activity.ComponentActivity
                import androidx.activity.compose.setContent
                import androidx.compose.foundation.layout.Arrangement
                import androidx.compose.foundation.layout.Column
                import androidx.compose.foundation.layout.fillMaxSize
                import androidx.compose.foundation.layout.padding
                import androidx.compose.material3.Button
                import androidx.compose.material3.MaterialTheme
                import androidx.compose.material3.Text
                import androidx.compose.runtime.Composable
                import androidx.compose.ui.Modifier
                import androidx.compose.ui.unit.dp
                import androidx.navigation.compose.NavHost
                import androidx.navigation.compose.composable
                import androidx.navigation.compose.rememberNavController

                class MainActivity : ComponentActivity() {
                    override fun onCreate(savedInstanceState: Bundle?) {
                        super.onCreate(savedInstanceState)
                        setContent {
                            MaterialTheme {
                                AppNavigation()
                            }
                        }
                    }
                }

                @Composable
                fun AppNavigation() {
                    val navController = rememberNavController()
                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("$safeName", style = MaterialTheme.typography.headlineMedium)
                                Button(onClick = { navController.navigate("detail") }) {
                                    Text("Open Details")
                                }
                            }
                        }
                        composable("detail") {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Details", style = MaterialTheme.typography.headlineSmall)
                                Button(onClick = { navController.popBackStack() }) {
                                    Text("Back")
                                }
                            }
                        }
                    }
                }
            """.trimIndent()

            WorkshopTemplate.GAME_CANVAS -> """
                package $safePkg

                import android.os.Bundle
                import androidx.activity.ComponentActivity
                import androidx.activity.compose.setContent
                import androidx.compose.foundation.Canvas
                import androidx.compose.foundation.layout.fillMaxSize
                import androidx.compose.runtime.Composable
                import androidx.compose.runtime.LaunchedEffect
                import androidx.compose.runtime.getValue
                import androidx.compose.runtime.mutableFloatStateOf
                import androidx.compose.runtime.remember
                import androidx.compose.runtime.setValue
                import androidx.compose.runtime.withFrameNanos
                import androidx.compose.ui.Modifier
                import androidx.compose.ui.geometry.Offset
                import androidx.compose.ui.graphics.Color

                class MainActivity : ComponentActivity() {
                    override fun onCreate(savedInstanceState: Bundle?) {
                        super.onCreate(savedInstanceState)
                        setContent { GameLoopScreen() }
                    }
                }

                @Composable
                fun GameLoopScreen() {
                    var ballX by remember { mutableFloatStateOf(240f) }
                    LaunchedEffect(Unit) {
                        while (true) {
                            withFrameNanos { _ -> ballX = (ballX + 4f) % 900f }
                        }
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(Color(0xFF4285F4), radius = 36f, center = Offset(ballX, size.height / 2f))
                    }
                }
            """.trimIndent()

            WorkshopTemplate.AI_POWERED -> """
                package $safePkg

                import android.os.Bundle
                import androidx.activity.ComponentActivity
                import androidx.activity.compose.setContent
                import androidx.compose.foundation.layout.Arrangement
                import androidx.compose.foundation.layout.Column
                import androidx.compose.foundation.layout.fillMaxSize
                import androidx.compose.foundation.layout.fillMaxWidth
                import androidx.compose.foundation.layout.padding
                import androidx.compose.material3.Button
                import androidx.compose.material3.MaterialTheme
                import androidx.compose.material3.OutlinedTextField
                import androidx.compose.material3.Text
                import androidx.compose.runtime.Composable
                import androidx.compose.runtime.getValue
                import androidx.compose.runtime.mutableStateOf
                import androidx.compose.runtime.remember
                import androidx.compose.runtime.setValue
                import androidx.compose.ui.Modifier
                import androidx.compose.ui.unit.dp

                class MainActivity : ComponentActivity() {
                    override fun onCreate(savedInstanceState: Bundle?) {
                        super.onCreate(savedInstanceState)
                        setContent {
                            MaterialTheme {
                                PromptWorkbenchScreen()
                            }
                        }
                    }
                }

                @Composable
                fun PromptWorkbenchScreen() {
                    var prompt by remember { mutableStateOf("") }
                    var output by remember { mutableStateOf("Ready for inference.") }
                    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("$safeName AI", style = MaterialTheme.typography.headlineSmall)
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            label = { Text("Ask model") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = { output = "Queued prompt: ${'$'}prompt" }) { Text("Run") }
                        Text(output)
                    }
                }
            """.trimIndent()

            else -> """
                package $safePkg

                import android.os.Bundle
                import androidx.activity.ComponentActivity
                import androidx.activity.compose.setContent
                import androidx.compose.foundation.layout.Arrangement
                import androidx.compose.foundation.layout.Column
                import androidx.compose.foundation.layout.Spacer
                import androidx.compose.foundation.layout.fillMaxSize
                import androidx.compose.foundation.layout.height
                import androidx.compose.foundation.layout.padding
                import androidx.compose.material3.Button
                import androidx.compose.material3.MaterialTheme
                import androidx.compose.material3.Surface
                import androidx.compose.material3.Text
                import androidx.compose.runtime.Composable
                import androidx.compose.runtime.getValue
                import androidx.compose.runtime.mutableIntStateOf
                import androidx.compose.runtime.remember
                import androidx.compose.runtime.setValue
                import androidx.compose.ui.Alignment
                import androidx.compose.ui.Modifier
                import androidx.compose.ui.unit.dp

                class MainActivity : ComponentActivity() {
                    override fun onCreate(savedInstanceState: Bundle?) {
                        super.onCreate(savedInstanceState)
                        setContent {
                            MaterialTheme {
                                Surface(modifier = Modifier.fillMaxSize()) {
                                    HomeScreen()
                                }
                            }
                        }
                    }
                }

                @Composable
                fun HomeScreen() {
                    var count by remember { mutableIntStateOf(0) }
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("$safeName", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { count++ }) {
                            Text("Tapped ${'$'}count times")
                        }
                    }
                }
            """.trimIndent()
        }
        writeRel(projDir, mainSourcePath, mainCode)

        if (!useCompose) {
            writeRel(
                projDir,
                "app/src/main/res/layout/activity_main.xml",
                """
                <?xml version="1.0" encoding="utf-8"?>
                <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                    android:layout_width="match_parent"
                    android:layout_height="match_parent"
                    android:gravity="center"
                    android:orientation="vertical"
                    android:padding="24dp">
                    <TextView
                        android:id="@+id/title_label"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="$safeName"
                        android:textSize="24sp" />
                    <Button
                        android:id="@+id/action_button"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="16dp"
                        android:text="Tap Me" />
                </LinearLayout>
                """.trimIndent()
            )
        }

        if (template == WorkshopTemplate.NDK_CPP) {
            writeRel(
                projDir,
                "app/src/main/cpp/native-lib.cpp",
                """
                #include <jni.h>
                #include <string>

                extern "C" JNIEXPORT jstring JNICALL
                Java_${safePkg.replace('.', '_')}_MainActivity_stringFromJNI(JNIEnv* env, jobject) {
                    std::string hello = "Hello from C++ in $safeName";
                    return env->NewStringUTF(hello.c_str());
                }
                """.trimIndent()
            )
            writeRel(
                projDir,
                "app/src/main/cpp/CMakeLists.txt",
                """
                cmake_minimum_required(VERSION 3.22.1)
                project("${safeName.lowercase(Locale.ROOT)}")
                add_library(native-lib SHARED native-lib.cpp)
                find_library(log-lib log)
                target_link_libraries(native-lib ${'$'}{log-lib})
                """.trimIndent()
            )
        }

        if (template == WorkshopTemplate.MULTI_MODULE) {
            writeRel(
                projDir,
                "core/build.gradle.kts",
                """
                plugins {
                    id("com.android.library")
                    id("org.jetbrains.kotlin.android")
                }

                android {
                    namespace = "$safePkg.core"
                    compileSdk = $boundedTargetSdk
                    defaultConfig { minSdk = $boundedMinSdk }
                }
                """.trimIndent()
            )
            writeRel(
                projDir,
                "data/build.gradle.kts",
                """
                plugins {
                    id("com.android.library")
                    id("org.jetbrains.kotlin.android")
                }

                android {
                    namespace = "$safePkg.data"
                    compileSdk = $boundedTargetSdk
                    defaultConfig { minSdk = $boundedMinSdk }
                }

                dependencies {
                    implementation(project(":core"))
                }
                """.trimIndent()
            )
            writeRel(
                projDir,
                "core/src/main/kotlin/CoreModels.kt",
                "package $safePkg.core\n\ndata class AppResult(val ok: Boolean, val message: String)\n"
            )
            writeRel(
                projDir,
                "data/src/main/kotlin/AppRepository.kt",
                "package $safePkg.data\n\nimport $safePkg.core.AppResult\n\nclass AppRepository {\n    fun health() = AppResult(true, \"ready\")\n}\n"
            )
        }

        if (includeUnitTests) {
            if (isJava) {
                writeRel(
                    projDir,
                    "app/src/test/java/$pkgPath/ExampleUnitTest.java",
                    """
                    package $safePkg;

                    import org.junit.Test;
                    import static org.junit.Assert.assertEquals;

                    public class ExampleUnitTest {
                        @Test
                        public void addition_isCorrect() {
                            assertEquals(4, 2 + 2);
                        }
                    }
                    """.trimIndent()
                )
            } else {
                writeRel(
                    projDir,
                    "app/src/test/kotlin/$pkgPath/ExampleUnitTest.kt",
                    """
                    package $safePkg

                    import org.junit.Assert.assertEquals
                    import org.junit.Test

                    class ExampleUnitTest {
                        @Test
                        fun addition_isCorrect() {
                            assertEquals(4, 2 + 2)
                        }
                    }
                    """.trimIndent()
                )
            }
        }

        if (includeCiWorkflow) {
            writeCiWorkflowInternal(projDir, safeName)
        }

        return readMeta(projDir)
    }

    fun listFileTree(projectId: String): List<WorkshopFileNode> {
        val dir = projectDir(projectId)
        if (!dir.exists()) return emptyList()
        val result = mutableListOf<WorkshopFileNode>()
        fun walk(current: File, depth: Int) {
            val children = current.listFiles()
                ?.filter { !it.name.startsWith(".nexora_meta") }
                ?.sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase(Locale.ROOT) }))
                .orEmpty()
            for (f in children) {
                val rel = f.relativeTo(dir).path.replace('\\', '/')
                result.add(
                    WorkshopFileNode(
                        relativePath = rel,
                        name = f.name,
                        isDirectory = f.isDirectory,
                        depth = depth,
                        sizeBytes = if (f.isFile) f.length() else 0L
                    )
                )
                if (f.isDirectory) walk(f, depth + 1)
            }
        }
        walk(dir, 0)
        return result
    }

    fun readFile(projectId: String, relativePath: String): String {
        val f = safeResolve(projectId, relativePath) ?: return ""
        return if (f.exists() && f.isFile) f.readText() else ""
    }

    fun writeFile(projectId: String, relativePath: String, content: String, saveCheckpoint: Boolean = true): Boolean {
        val f = safeResolve(projectId, relativePath) ?: return false
        if (saveCheckpoint && f.exists() && f.isFile) {
            val prev = f.readText()
            if (prev != content) {
                addCheckpoint(projectId, relativePath, "Auto before edit", prev)
            }
        }
        f.parentFile?.mkdirs()
        f.writeText(content)
        projectDir(projectId).setLastModified(System.currentTimeMillis())
        return true
    }

    fun createDirectory(projectId: String, relativePath: String): Boolean {
        val dir = safeResolve(projectId, relativePath) ?: return false
        if (dir.exists()) return dir.isDirectory
        val ok = dir.mkdirs()
        if (ok) projectDir(projectId).setLastModified(System.currentTimeMillis())
        return ok
    }

    fun deleteFile(projectId: String, relativePath: String): Boolean {
        val base = projectDir(projectId).canonicalFile
        val f = safeResolve(projectId, relativePath) ?: return false
        if (f.path == base.path) return false
        return if (f.exists()) f.deleteRecursively() else false
    }

    fun renameFile(projectId: String, relativePath: String, newName: String): String? {
        val clean = newName.trim()
        if (clean.isEmpty() || clean == "." || clean == ".." ||
            clean.contains('/') || clean.contains('\\') ||
            clean.contains('\u0000') || clean.startsWith(".nexora_meta")
        ) return null
        val base = projectDir(projectId).canonicalFile
        val src = safeResolve(projectId, relativePath) ?: return null
        if (!src.exists() || src.path == base.path) return null
        val parent = src.parentFile ?: return null
        val dest = File(parent, clean).canonicalFile
        if (!(dest.path.startsWith(base.path + File.separator))) return null
        if (dest.exists()) return null
        return if (src.renameTo(dest)) {
            projectDir(projectId).setLastModified(System.currentTimeMillis())
            dest.relativeTo(base).path.replace('\\', '/')
        } else null
    }

    fun duplicateFile(projectId: String, relativePath: String): String? {
        val base = projectDir(projectId).canonicalFile
        val src = safeResolve(projectId, relativePath) ?: return null
        if (!src.exists() || !src.isFile) return null
        val baseName = src.nameWithoutExtension
        val ext = src.extension.let { if (it.isNotEmpty()) ".$it" else "" }
        var idx = 1
        var dest = File(src.parentFile, "${baseName}_copy$ext")
        while (dest.exists()) {
            idx++
            dest = File(src.parentFile, "${baseName}_copy$idx$ext")
        }
        val canonicalDest = dest.canonicalFile
        if (!(canonicalDest.path.startsWith(base.path + File.separator))) return null
        src.copyTo(canonicalDest, overwrite = false)
        projectDir(projectId).setLastModified(System.currentTimeMillis())
        return canonicalDest.relativeTo(base).path.replace('\\', '/')
    }

    fun deleteProject(projectId: String): Boolean {
        val dir = projectDir(projectId)
        checkpoints.remove(projectId)
        return dir.exists() && dir.deleteRecursively()
    }

    fun getCheckpoints(projectId: String, relativePath: String? = null): List<FileCheckpoint> {
        val list = checkpoints[projectId].orEmpty()
        return if (relativePath == null) list else list.filter { it.relativePath == relativePath }
    }

    fun addCheckpoint(projectId: String, relativePath: String, label: String, content: String) {
        val list = checkpoints.getOrPut(projectId) { mutableListOf() }
        list.add(
            0,
            FileCheckpoint(
                id = "cp_${System.currentTimeMillis()}",
                relativePath = relativePath,
                label = label,
                timestampMs = System.currentTimeMillis(),
                content = content
            )
        )
        if (list.size > 25) list.removeAt(list.lastIndex)
    }

    // --- Real Gradle Build Configuration & Audit Helpers ---

    fun readGradleSdkConfig(projectId: String): GradleSdkConfig {
        val gradle = readFile(projectId, "app/build.gradle.kts")
        val namespace = Regex("""namespace\s*=\s*"([^"]+)"""").find(gradle)?.groupValues?.get(1) ?: "com.example.app"
        val compileSdk = Regex("""compileSdk\s*=\s*(\d+)""").find(gradle)?.groupValues?.get(1)?.toIntOrNull() ?: 35
        val minSdk = Regex("""minSdk\s*=\s*(\d+)""").find(gradle)?.groupValues?.get(1)?.toIntOrNull() ?: 24
        val targetSdk = Regex("""targetSdk\s*=\s*(\d+)""").find(gradle)?.groupValues?.get(1)?.toIntOrNull() ?: 35
        val composeEnabled = Regex("""compose\s*=\s*(true|false)""").find(gradle)?.groupValues?.get(1)?.toBooleanStrictOrNull() ?: true
        return GradleSdkConfig(namespace, compileSdk, minSdk, targetSdk, composeEnabled)
    }

    fun updateGradleSdk(projectId: String, minSdk: Int, targetSdk: Int, compileSdk: Int): Boolean {
        val gradle = readFile(projectId, "app/build.gradle.kts")
        if (gradle.isBlank()) return false
        val safeMin = minSdk.coerceIn(21, 34)
        val safeTarget = targetSdk.coerceIn(safeMin, 36)
        val safeCompile = compileSdk.coerceIn(safeTarget, 36)
        var updated = gradle
        updated = updated.replace(Regex("""compileSdk\s*=\s*\d+"""), "compileSdk = $safeCompile")
        updated = updated.replace(Regex("""minSdk\s*=\s*\d+"""), "minSdk = $safeMin")
        updated = updated.replace(Regex("""targetSdk\s*=\s*\d+"""), "targetSdk = $safeTarget")
        val wrote = writeFile(projectId, "app/build.gradle.kts", updated, saveCheckpoint = true)
        if (wrote) {
            updateMetaField(projectId, "minSdk", safeMin.toString())
            updateMetaField(projectId, "targetSdk", safeTarget.toString())
        }
        return wrote
    }

    fun listGradleDependencies(projectId: String): List<GradleDependency> {
        val gradle = readFile(projectId, "app/build.gradle.kts")
        if (gradle.isBlank()) return emptyList()
        val pattern = Regex("""(implementation|testImplementation|androidTestImplementation|debugImplementation|api)\(\s*"([^"]+)"\s*\)""")
        return pattern.findAll(gradle).map { m ->
            val config = m.groupValues[1]
            val coord = m.groupValues[2]
            val parts = coord.split(':')
            GradleDependency(
                configuration = config,
                coordinate = coord,
                group = parts.getOrElse(0) { "" },
                artifact = parts.getOrElse(1) { coord },
                version = parts.getOrElse(2) { "BOM" }
            )
        }.toList()
    }

    fun addGradleDependency(projectId: String, configuration: String, coordinate: String): String? {
        val allowedConfigs = setOf("implementation", "testImplementation", "androidTestImplementation", "debugImplementation")
        val cfg = if (configuration in allowedConfigs) configuration else "implementation"
        val cleanCoord = coordinate.trim()
        validateDependencyCoordinate(cleanCoord)?.let { return it }
        val gradle = readFile(projectId, "app/build.gradle.kts")
        if (gradle.isBlank()) return "Missing app/build.gradle.kts"
        if (gradle.contains("\"$cleanCoord\"")) return "Dependency already present."
        val line = "    $cfg(\"$cleanCoord\")"
        val depsIdx = gradle.indexOf("dependencies {")
        val updated = if (depsIdx >= 0) {
            val closeIdx = gradle.lastIndexOf('}')
            if (closeIdx > depsIdx) {
                gradle.substring(0, closeIdx).trimEnd() + "\n$line\n}\n"
            } else {
                gradle + "\n$line\n"
            }
        } else {
            gradle.trimEnd() + "\n\ndependencies {\n$line\n}\n"
        }
        return if (writeFile(projectId, "app/build.gradle.kts", updated, saveCheckpoint = true)) null else "Failed to write Gradle script."
    }

    fun removeGradleDependency(projectId: String, coordinate: String): Boolean {
        val gradle = readFile(projectId, "app/build.gradle.kts")
        if (gradle.isBlank()) return false
        val lines = gradle.lines()
        val filtered = lines.filterNot { it.contains("\"$coordinate\"") }
        if (filtered.size == lines.size) return false
        return writeFile(projectId, "app/build.gradle.kts", filtered.joinToString("\n"), saveCheckpoint = true)
    }

    fun writeCiWorkflow(projectId: String): Boolean {
        val dir = projectDir(projectId)
        if (!dir.exists()) return false
        val meta = readMeta(dir)
        writeCiWorkflowInternal(dir, meta.name)
        dir.setLastModified(System.currentTimeMillis())
        return true
    }

    private fun writeCiWorkflowInternal(projDir: File, projectName: String) {
        writeRel(
            projDir,
            ".github/workflows/android.yml",
            """
            name: Build $projectName

            on:
              push:
                branches: [ "main" ]
              pull_request:
                branches: [ "main" ]
              workflow_dispatch:

            jobs:
              build:
                runs-on: ubuntu-latest
                steps:
                  - name: Checkout repository
                    uses: actions/checkout@v4

                  - name: Set up JDK 17
                    uses: actions/setup-java@v4
                    with:
                      distribution: temurin
                      java-version: "17"

                  - name: Setup Gradle
                    uses: gradle/actions/setup-gradle@v4

                  - name: Run unit tests
                    run: gradle testDebugUnitTest

                  - name: Assemble debug APK
                    run: gradle assembleDebug

                  - name: Upload APK artifact
                    uses: actions/upload-artifact@v4
                    with:
                      name: $projectName-debug-apk
                      path: app/build/outputs/apk/debug/*.apk
            """.trimIndent()
        )
    }

    fun runGradleAudit(projectId: String, taskName: String): GradleAuditResult {
        val start = System.currentTimeMillis()
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val logs = mutableListOf<String>()
        val dir = projectDir(projectId)
        val meta = readMeta(dir)

        logs += "[$stamp] > Task :$taskName (static & config verification)"
        logs += "[$stamp]   Project: ${meta.name} (${meta.packageName})"
        logs += "[$stamp]   Language: ${meta.language} · minSdk=${meta.minSdk} · targetSdk=${meta.targetSdk}"

        val diagnostics = runStaticValidation(projectId)
        val deps = listGradleDependencies(projectId)
        val sdk = readGradleSdkConfig(projectId)

        val extraIssues = mutableListOf<DiagnosticIssue>()
        if (sdk.minSdk > sdk.targetSdk) {
            extraIssues += DiagnosticIssue("app/build.gradle.kts", 1, "ERROR", "minSdk (${sdk.minSdk}) cannot exceed targetSdk (${sdk.targetSdk})")
        }
        if (sdk.compileSdk < sdk.targetSdk) {
            extraIssues += DiagnosticIssue("app/build.gradle.kts", 1, "WARN", "compileSdk (${sdk.compileSdk}) is below targetSdk (${sdk.targetSdk})")
        }
        deps.forEach { dep ->
            val issue = validateDependencyCoordinate(dep.coordinate)
            if (issue != null && dep.version != "BOM") {
                extraIssues += DiagnosticIssue("app/build.gradle.kts", 1, "WARN", "Check dependency '${dep.coordinate}': $issue")
            }
        }
        if (taskName == "testDebugUnitTest") {
            val testFiles = dir.walkTopDown().filter {
                it.isFile && it.path.contains("/test/") && (it.extension == "kt" || it.extension == "java")
            }.toList()
            logs += "[$stamp] > Task :app:scanUnitTests -> ${testFiles.size} test file(s) detected"
            if (testFiles.isEmpty()) {
                extraIssues += DiagnosticIssue("app/src/test", 1, "WARN", "No unit test files found under app/src/test")
            }
        }

        val allIssues = (diagnostics.filterNot { it.filePath == "project" && it.severity == "INFO" } + extraIssues)
            .ifEmpty { diagnostics }
        val errors = allIssues.count { it.severity == "ERROR" }
        val warnings = allIssues.count { it.severity == "WARN" }

        logs += "[$stamp] > Task :app:validateDependencies -> ${deps.size} declared coordinate(s)"
        logs += "[$stamp] > Task :app:verifyResourcesAndSources -> $errors error(s), $warnings warning(s)"
        allIssues.take(8).forEach { issue ->
            logs += "[$stamp]   [${issue.severity}] ${issue.filePath}:${issue.line} — ${issue.message}"
        }

        val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
        val ok = errors == 0
        logs += if (ok) {
            "[$stamp] STATIC CHECK PASSED in ${elapsed}ms"
        } else {
            "[$stamp] STATIC CHECK FAILED ($errors error(s)) in ${elapsed}ms"
        }
        logs += "[$stamp] Note: Full APK/AAB bytecode compilation runs in Android Studio or via GitHub Actions CI (.github/workflows/android.yml)."

        return GradleAuditResult(
            taskName = taskName,
            succeeded = ok,
            errorCount = errors,
            warningCount = warnings,
            durationMs = elapsed,
            logLines = logs,
            diagnostics = allIssues
        )
    }

    fun runStaticValidation(projectId: String): List<DiagnosticIssue> {
        val dir = projectDir(projectId)
        val issues = mutableListOf<DiagnosticIssue>()
        val files = dir.walkTopDown().filter { it.isFile && !it.name.startsWith(".nexora_meta") }.toList()
        if (files.none { it.name == "AndroidManifest.xml" }) {
            issues.add(DiagnosticIssue("app/src/main/AndroidManifest.xml", 1, "ERROR", "Missing AndroidManifest.xml"))
        }
        if (files.none { it.name == "build.gradle.kts" || it.name == "build.gradle" }) {
            issues.add(DiagnosticIssue("app/build.gradle.kts", 1, "ERROR", "Missing Gradle build script"))
        }
        files.forEach { file ->
            val rel = file.relativeTo(dir).path.replace('\\', '/')
            val text = runCatching { file.readText() }.getOrDefault("")
            when (file.extension.lowercase(Locale.ROOT)) {
                "kt", "java", "cpp", "c", "kts" -> {
                    val sanitized = stripCommentsAndStrings(text)
                    val openBraces = sanitized.count { it == '{' }
                    val closeBraces = sanitized.count { it == '}' }
                    if (openBraces != closeBraces) {
                        issues.add(
                            DiagnosticIssue(
                                rel,
                                text.lines().size,
                                "ERROR",
                                "Unbalanced braces: $openBraces '{' vs $closeBraces '}'"
                            )
                        )
                    }
                    val openParens = sanitized.count { it == '(' }
                    val closeParens = sanitized.count { it == ')' }
                    if (openParens != closeParens) {
                        issues.add(
                            DiagnosticIssue(
                                rel,
                                text.lines().size,
                                "WARN",
                                "Unbalanced parentheses: $openParens '(' vs $closeParens ')'"
                            )
                        )
                    }
                    text.lines().forEachIndexed { i, line ->
                        if (line.contains("TODO")) {
                            issues.add(DiagnosticIssue(rel, i + 1, "INFO", line.trim().take(80)))
                        }
                    }
                }
                "xml" -> {
                    if (!text.contains("<?xml") && rel.endsWith("Manifest.xml")) {
                        issues.add(DiagnosticIssue(rel, 1, "WARN", "Manifest missing XML declaration header"))
                    }
                    val mismatch = checkXmlTagBalance(text)
                    if (mismatch != null) {
                        issues.add(DiagnosticIssue(rel, 1, "WARN", mismatch))
                    }
                }
            }
        }
        if (issues.isEmpty()) {
            issues.add(DiagnosticIssue("project", 0, "INFO", "All ${files.size} files passed static syntax & manifest checks."))
        }
        return issues
    }

    fun exportProjectZip(projectId: String): File? {
        val dir = projectDir(projectId)
        if (!dir.exists()) return null
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        pruneOldExports(exportDir, keepLatest = 5)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val zipFile = File(exportDir, "${projectId}_$stamp.zip")
        return runCatching {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                dir.walkTopDown().filter { it.isFile && !it.name.startsWith(".nexora_meta") }.forEach { file ->
                    val entryName = file.relativeTo(dir).path.replace('\\', '/')
                    zos.putNextEntry(ZipEntry(entryName))
                    file.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            zipFile
        }.getOrNull()
    }

    private fun pruneOldExports(exportDir: File, keepLatest: Int) {
        val zips = exportDir.listFiles { f -> f.isFile && f.extension == "zip" }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        zips.drop(keepLatest).forEach { it.delete() }
    }

    private fun updateMetaField(projectId: String, key: String, value: String) {
        val metaFile = File(projectDir(projectId), ".nexora_meta.properties")
        if (!metaFile.exists()) return
        val lines = metaFile.readLines().toMutableList()
        val idx = lines.indexOfFirst { it.startsWith("$key=") }
        if (idx >= 0) lines[idx] = "$key=$value" else lines.add("$key=$value")
        metaFile.writeText(lines.joinToString("\n"))
    }

    private fun readMeta(dir: File): WorkshopProjectMeta {
        val metaFile = File(dir, ".nexora_meta.properties")
        val props = mutableMapOf<String, String>()
        if (metaFile.exists()) {
            metaFile.readLines().forEach { line ->
                val idx = line.indexOf('=')
                if (idx > 0) props[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
            }
        }
        val files = dir.walkTopDown().filter { it.isFile && !it.name.startsWith(".nexora_meta") }.toList()
        return WorkshopProjectMeta(
            id = dir.name,
            name = props["name"] ?: dir.name,
            packageName = props["packageName"] ?: "com.example.${dir.name}",
            language = props["language"] ?: "Kotlin",
            minSdk = props["minSdk"]?.toIntOrNull() ?: 24,
            targetSdk = props["targetSdk"]?.toIntOrNull() ?: 35,
            template = props["template"] ?: "Compose",
            fileCount = files.size,
            totalBytes = files.sumOf { it.length() },
            lastModifiedMs = dir.lastModified()
        )
    }

    private fun projectDir(projectId: String): File {
        val safeId = projectId.replace(Regex("[^a-zA-Z0-9_-]"), "").ifBlank { "default" }
        return File(rootDir, safeId)
    }

    private fun safeResolve(projectId: String, relativePath: String): File? {
        val trimmed = relativePath.trim().replace('\\', '/')
        if (trimmed.isEmpty() || trimmed.contains('\u0000')) return null
        if (trimmed.split('/').any { it == ".." || it.startsWith(".nexora_meta") }) return null
        val base = projectDir(projectId).canonicalFile
        val target = File(base, trimmed.trimStart('/')).canonicalFile
        return if (target.path == base.path || target.path.startsWith(base.path + File.separator)) target else null
    }

    private fun writeRel(root: File, relPath: String, content: String) {
        val f = File(root, relPath)
        f.parentFile?.mkdirs()
        f.writeText(content)
    }

    companion object {
        fun validateProjectName(name: String): String? {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return "Enter an app name."
            if (trimmed.length < 2) return "Use at least 2 characters."
            if (trimmed.length > 40) return "Keep app name under 40 characters."
            if (!Regex("^[a-zA-Z0-9][a-zA-Z0-9_ -]*$").matches(trimmed)) {
                return "Use letters, numbers, spaces, hyphens, or underscores."
            }
            return null
        }

        fun validatePackageName(pkg: String): String? {
            val trimmed = pkg.trim()
            if (trimmed.isEmpty()) return "Enter a package name."
            if (trimmed != trimmed.lowercase(Locale.ROOT)) return "Use lowercase letters only."
            val segments = trimmed.split('.')
            if (segments.size < 2) return "Use at least two dot-separated segments (e.g., com.example.app)."
            val validSegment = Regex("^[a-z][a-z0-9_]*$")
            if (segments.any { !validSegment.matches(it) }) {
                return "Each segment must start with a letter and use lowercase letters, numbers, or _."
            }
            return null
        }

        fun validateDependencyCoordinate(coord: String): String? {
            val clean = coord.trim()
            val parts = clean.split(':')
            if (parts.size !in 2..3) return "Use group:artifact:version format."
            if (parts.any { it.isBlank() || it.contains(' ') || it.contains('"') }) {
                return "Coordinate cannot contain spaces or quotes."
            }
            if (!Regex("^[a-zA-Z0-9._-]+$").matches(parts[0]) || !Regex("^[a-zA-Z0-9._-]+$").matches(parts[1])) {
                return "Invalid group or artifact name."
            }
            return null
        }

        /**
         * Replaces string/char literals and line/block comments with spaces so brace and parenthesis
         * checks never report false positives on syntax characters inside strings or comments.
         */
        fun stripCommentsAndStrings(code: String): String {
            val out = StringBuilder(code.length)
            var i = 0
            while (i < code.length) {
                val c = code[i]
                val next = code.getOrNull(i + 1)
                when {
                    c == '/' && next == '/' -> {
                        while (i < code.length && code[i] != '\n') {
                            out.append(' ')
                            i++
                        }
                    }
                    c == '/' && next == '*' -> {
                        out.append("  ")
                        i += 2
                        while (i < code.length) {
                            if (code[i] == '*' && code.getOrNull(i + 1) == '/') {
                                out.append("  ")
                                i += 2
                                break
                            }
                            out.append(if (code[i] == '\n') '\n' else ' ')
                            i++
                        }
                    }
                    c == '"' && next == '"' && code.getOrNull(i + 2) == '"' -> {
                        out.append("   ")
                        i += 3
                        while (i < code.length) {
                            if (code[i] == '"' && code.getOrNull(i + 1) == '"' && code.getOrNull(i + 2) == '"') {
                                out.append("   ")
                                i += 3
                                break
                            }
                            out.append(if (code[i] == '\n') '\n' else ' ')
                            i++
                        }
                    }
                    c == '"' -> {
                        out.append(' ')
                        i++
                        while (i < code.length) {
                            if (code[i] == '\\' && i + 1 < code.length) {
                                out.append("  ")
                                i += 2
                                continue
                            }
                            val ch = code[i]
                            out.append(if (ch == '\n') '\n' else ' ')
                            i++
                            if (ch == '"') break
                        }
                    }
                    c == '\'' -> {
                        out.append(' ')
                        i++
                        while (i < code.length) {
                            if (code[i] == '\\' && i + 1 < code.length) {
                                out.append("  ")
                                i += 2
                                continue
                            }
                            val ch = code[i]
                            out.append(if (ch == '\n') '\n' else ' ')
                            i++
                            if (ch == '\'') break
                        }
                    }
                    else -> {
                        out.append(c)
                        i++
                    }
                }
            }
            return out.toString()
        }

        /**
         * Multiline- and self-closing-aware XML tag balance check after stripping XML comments.
         */
        fun checkXmlTagBalance(xml: String): String? {
            val cleaned = xml
                .replace(Regex("<!--[\\s\\S]*?-->"), "")
                .replace(Regex("<\\?[\\s\\S]*?\\?>"), "")
            val stack = ArrayDeque<String>()
            val tagRegex = Regex("<(/?)([a-zA-Z_][a-zA-Z0-9_.:-]*)(?:[^>\"]|\"[^\"]*\")*>")
            for (m in tagRegex.findAll(cleaned)) {
                val isClosing = m.groupValues[1] == "/"
                val tagName = m.groupValues[2]
                val isSelfClosing = !isClosing && m.value.endsWith("/>")
                if (isSelfClosing) continue
                if (!isClosing) {
                    stack.addLast(tagName)
                } else {
                    if (stack.isEmpty()) {
                        return "Unexpected closing tag </$tagName>"
                    }
                    val top = stack.removeLast()
                    if (top != tagName) {
                        return "XML tag mismatch: expected </$top> but found </$tagName>"
                    }
                }
            }
            return if (stack.isNotEmpty()) {
                "Unclosed XML tag <${stack.last()}>"
            } else null
        }

        fun computeSimpleDiff(oldText: String, newText: String): List<Pair<String, String>> {
            val oldLines = oldText.lines()
            val newLines = newText.lines()
            val out = mutableListOf<Pair<String, String>>()
            val maxLen = maxOf(oldLines.size, newLines.size)
            for (i in 0 until maxLen) {
                val o = oldLines.getOrNull(i)
                val n = newLines.getOrNull(i)
                when {
                    o == n && o != null -> out.add(" " to o)
                    o != null && n == null -> out.add("-" to o)
                    o == null && n != null -> out.add("+" to n)
                    else -> {
                        out.add("-" to o.orEmpty())
                        out.add("+" to n.orEmpty())
                    }
                }
            }
            return out
        }

        fun formatCodeBasic(code: String): String {
            var indent = 0
            val out = StringBuilder()
            for (raw in code.lines()) {
                val line = raw.trim()
                if (line.startsWith("}") || line.startsWith("]") || line.startsWith(")")) {
                    indent = (indent - 1).coerceAtLeast(0)
                }
                if (line.isNotEmpty()) {
                    out.append("    ".repeat(indent)).append(line).append('\n')
                } else {
                    out.append('\n')
                }
                if (line.endsWith("{") || line.endsWith("(")) {
                    indent++
                }
            }
            return out.toString().trimEnd() + "\n"
        }
    }
}
