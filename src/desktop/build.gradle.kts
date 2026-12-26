import java.io.File

plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

// O Gradle pode continuar rodando no JBR do Android Studio. Para empacotar,
// o Compose Desktop aceita um JDK separado pela propriedade application.javaHome.
// Procuramos primeiro os caminhos informados pelo usuário e depois locais comuns.
fun localizarJdkComJpackage(): File? {
    val ambiente = System.getenv()
    val raizes = listOfNotNull(
        ambiente["TORMENTA_JDK_HOME"],
        ambiente["JAVA_HOME"],
        ambiente["JDK_HOME"],
        ambiente["USERPROFILE"]?.let { "$it\\.jdks" },
        ambiente["USERPROFILE"]?.let { "$it\\.gradle\\jdks" },
        ambiente["ProgramFiles"]?.let { "$it\\Eclipse Adoptium" },
        ambiente["ProgramFiles"]?.let { "$it\\Microsoft" },
        ambiente["ProgramFiles"]?.let { "$it\\Java" },
        ambiente["ProgramFiles"]?.let { "$it\\Amazon Corretto" },
        ambiente["ProgramFiles"]?.let { "$it\\Zulu" },
        ambiente["ProgramFiles"]?.let { "$it\\BellSoft" },
        ambiente["LOCALAPPDATA"]?.let { "$it\\Programs\\Eclipse Adoptium" }
    )

    val candidatos = mutableListOf<File>()
    raizes.forEach { caminho ->
        val raiz = File(caminho)
        if (raiz.isDirectory) {
            candidatos += raiz
            raiz.listFiles()
                ?.filter { it.isDirectory }
                ?.sortedByDescending { it.name }
                ?.let(candidatos::addAll)
        }
    }

    val nomeJpackage = if (System.getProperty("os.name").contains("Windows", ignoreCase = true)) {
        "jpackage.exe"
    } else {
        "jpackage"
    }
    val nomeJavac = if (System.getProperty("os.name").contains("Windows", ignoreCase = true)) {
        "javac.exe"
    } else {
        "javac"
    }

    return candidatos.distinct().firstOrNull { candidato ->
        val possuiFerramentas = File(candidato, "bin/$nomeJpackage").isFile &&
            File(candidato, "bin/$nomeJavac").isFile
        val versao = File(candidato, "release").takeIf { it.isFile }
            ?.readLines()
            ?.firstOrNull { it.startsWith("JAVA_VERSION=") }
            ?.substringAfter('=')
            ?.trim('"')
        val major = versao?.substringBefore('.')?.toIntOrNull()
        possuiFerramentas && major != null && major >= 21
    }
}

val jdkParaEmpacotamento = localizarJdkComJpackage()

kotlin {
    jvm("desktop")
    jvmToolchain(21)

    sourceSets {
        val desktopMain by getting {
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.ui)
                implementation(compose.desktop.common)
                implementation(project(":shared"))
                implementation("me.friwi:jcefmaven:152.0.6")
                implementation("org.sejda.imageio:webp-imageio:0.1.6")
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
            }
        }
        val desktopTest by getting {
            dependencies { implementation(kotlin("test")) }
        }
    }
}

compose.desktop {
    application {
        // Permite empacotar pelo Android Studio mesmo quando o Gradle roda no JBR.
        // A propriedade aponta o jpackage/jlink para um JDK completo já instalado.
        if (jdkParaEmpacotamento != null) {
            javaHome = jdkParaEmpacotamento.absolutePath
        }

        mainClass = "br.com.tormenta.companion.MainKt"
        nativeDistributions {
            targetFormats(
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi
            )
            packageName = "Tormenta Livros"
            packageVersion = "1.4.0"
            description = "Biblioteca digital de leitura para Tormenta20"
            vendor = "Projeto comunitário independente"
            modules("java.desktop", "java.logging", "java.naming", "jdk.unsupported")
            windows {
                menuGroup = "Tormenta Livros"
                perUserInstall = true
                dirChooser = true
                upgradeUuid = "a7b2f2e4-3f0d-4f5b-8f6f-2c0c14d9a271"
                val localIcon = project.file("src/desktopMain/composeResources/files/assets/branding/tormenta-app.ico")
                if (localIcon.exists()) iconFile.set(localIcon)
            }
        }
    }
}

// Mantém o JavaScript compartilhado em uma única fonte para desktop e Android.
val syncReaderBridgeScript by tasks.registering(Copy::class) {
    from(rootProject.file("src/commonMain/resources/anyflip-reader-bridge.js"))
    into(layout.projectDirectory.dir("src/desktopMain/composeResources/files/assets/scripts"))
    rename { "anyflip-reader-bridge.js" }
}

// Declara a dependência da tarefa de recursos do Compose.
tasks.matching {
    it.name == "copyNonXmlValueResourcesForDesktopMain"
}.configureEach {
    dependsOn(syncReaderBridgeScript)
}

// Usa commonMain como origem única das capas e da identidade visual compartilhada.
// Fontes, ornamentos e scripts permanecem recursos específicos do Desktop.
val syncDesktopAssets by tasks.registering(Copy::class) {
    dependsOn(syncReaderBridgeScript)
    from(rootProject.file("src/commonMain/resources/assets")) {
        exclude("branding/tormenta-app.ico")
    }
    from(layout.projectDirectory.dir("src/desktopMain/composeResources/files/assets")) {
        include("fonts/**", "decorations/**", "scripts/**")
    }
    into(layout.projectDirectory.dir("src/desktopMain/resources/assets"))
}

tasks.named("desktopProcessResources") {
    dependsOn(syncDesktopAssets)
}

// A execução normal pode continuar usando o JBR do Android Studio. O instalador
// usa o JDK completo localizado acima, por meio de application.javaHome.
val verificarJdkParaInstalador by tasks.registering {
    group = "verification"
    description = "Verifica se há um JDK completo com jpackage para gerar instaladores."

    doLast {
        val jdk = jdkParaEmpacotamento
        val nomeJpackage = if (System.getProperty("os.name").contains("Windows", ignoreCase = true)) {
            "jpackage.exe"
        } else {
            "jpackage"
        }
        val nomeJavac = if (System.getProperty("os.name").contains("Windows", ignoreCase = true)) {
            "javac.exe"
        } else {
            "javac"
        }
        val jpackage = jdk?.resolve("bin/$nomeJpackage")
        val javac = jdk?.resolve("bin/$nomeJavac")

        if (jdk == null || jpackage == null || javac == null || !jpackage.isFile || !javac.isFile) {
            throw GradleException(
                """
                |Não encontrei um JDK completo para empacotar o Tormenta Livros.
                |
                |O Gradle pode continuar usando o JBR do Android Studio para executar o aplicativo.
                |Para EXE/MSI, o Compose Desktop precisa de um JDK 21+ com jpackage e javac.
                |O projeto procura esse JDK automaticamente e o informa ao Compose por javaHome.
                |
                |Locais pesquisados automaticamente:
                | - TORMENTA_JDK_HOME / JAVA_HOME / JDK_HOME
                | - %USERPROFILE%\.jdks e %USERPROFILE%\.gradle\jdks
                | - Pastas comuns em %ProgramFiles% e %LOCALAPPDATA%
                |
                |Instale um JDK 21 pelo Android Studio (Download JDK) ou use um JDK 21 completo.
                |Depois execute novamente :desktop:packageExe ou :desktop:packageMsi.
                |Também é possível definir TORMENTA_JDK_HOME para a pasta do JDK.
                """.trimMargin()
            )
        }

        logger.lifecycle("JDK selecionado para empacotamento: ${jdk.absolutePath}")
        logger.lifecycle("JVM que executa o Gradle: ${System.getProperty("java.home")}")
        logger.lifecycle("jpackage: ${jpackage.absolutePath}")
    }
}

tasks.matching { it.name == "checkRuntime" }.configureEach {
    dependsOn(verificarJdkParaInstalador)
}
