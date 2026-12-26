plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.android.kotlin.multiplatform.library")
}

kotlin {
    jvm()
    android {
        namespace = "br.com.tormenta.companion.shared"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 24
        // A biblioteca compartilhada mantém bytecode Android compatível e enxuto.
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }
    jvmToolchain(21)

    sourceSets {
        val commonMain by getting {
            // O módulo Gradle :shared fica diretamente em src/.
            // Os source sets são irmãos do build.gradle.kts desse módulo.
            kotlin.setSrcDirs(listOf("commonMain/kotlin"))
            // Os arquivos físicos continuam centralizados em commonMain/resources,
            // mas não são empacotados pelo artefato :shared.
            // Android e Desktop os copiam uma única vez para os recursos de cada plataforma.
            // O JS da ponte também é copiado diretamente pelas tarefas dos módulos de plataforma.
            resources.setSrcDirs(emptyList<String>())
            dependencies {
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
                api(compose.runtime)
                api(compose.foundation)
                api(compose.material3)
                api(compose.ui)
                api("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
                api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
            }
        }

        val jvmMain by getting {
            kotlin.setSrcDirs(listOf("jvmMain/kotlin"))
            resources.setSrcDirs(listOf("jvmMain/resources"))
            dependencies {
                // viewModelScope precisa do Main dispatcher no Compose Desktop.
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.11.0")
            }
        }

        val commonTest by getting {
            kotlin.setSrcDirs(listOf("commonTest/kotlin"))
            resources.setSrcDirs(listOf("commonTest/resources"))
            dependencies {
                implementation(kotlin("test"))
            }
        }
    }
}
