import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

/** Copia a ponte compartilhada para os assets gerados de cada variante Android. */
abstract class GenerateReaderBridgeAssets : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val source = sourceFile.get().asFile
        if (!source.isFile) {
            throw GradleException("Ponte JavaScript do leitor não encontrada: ${source.absolutePath}")
        }

        val destinationDirectory = outputDirectory.get().asFile
        if (!destinationDirectory.exists() && !destinationDirectory.mkdirs()) {
            throw GradleException("Não foi possível criar a pasta de assets: ${destinationDirectory.absolutePath}")
        }

        val destination = File(destinationDirectory, "anyflip-reader-bridge.js")
        if (!destination.isFile || !source.readBytes().contentEquals(destination.readBytes())) {
            source.copyTo(destination, overwrite = true)
        }
    }
}

// Copia os recursos comuns para o APK, omitindo o ícone Windows .ico.
val prepareCommonAndroidAssets by tasks.registering(Copy::class) {
    from(rootProject.file("src/commonMain/resources/assets")) {
        exclude("branding/tormenta-app.ico")
    }
    into(layout.buildDirectory.dir("generated/commonAndroidAssets"))
}

android {
    namespace = "br.com.tormenta.companion.android"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "br.com.tormenta.companion.android"
        minSdk = 24
        targetSdk = 36
        versionCode = 4
        versionName = "1.4.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
    }

    // A pasta gerada contém os recursos compartilhados, sem o ícone ICO exclusivo do Desktop.
    // O módulo :shared exclui assets/** dos próprios recursos para evitar entradas duplicadas.
    sourceSets.getByName("main").assets.directories.add(
        layout.buildDirectory.dir("generated/commonAndroidAssets").get().asFile.absolutePath
    )

    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "/META-INF/DEPENDENCIES"
        )
    }
}

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn(prepareCommonAndroidAssets)
}

val sharedReaderBridge = rootProject.file("src/commonMain/resources/anyflip-reader-bridge.js")

androidComponents {
    onVariants { variant ->
        val variantSuffix = variant.name.replaceFirstChar { it.uppercase() }
        val generateReaderBridgeAssets = tasks.register<GenerateReaderBridgeAssets>(
            "generate${variantSuffix}ReaderBridgeAssets"
        ) {
            sourceFile.set(sharedReaderBridge)
            outputDirectory.set(layout.buildDirectory.dir("generated/readerAssets/${variant.name}"))
        }

        // A API de variantes registra a saída gerada e liga automaticamente
        // a tarefa ao processamento de assets da variante correspondente.
        variant.sources.assets?.addGeneratedSourceDirectory(
            generateReaderBridgeAssets,
            GenerateReaderBridgeAssets::outputDirectory
        )
    }
}

dependencies {
    implementation(project(":shared"))

    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.webkit:webkit:1.18.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
