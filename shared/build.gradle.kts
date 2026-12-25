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
        commonMain.dependencies {
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
            api(compose.runtime)
            api(compose.foundation)
            api(compose.material3)
            api(compose.ui)
            api("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
            api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
        }

        jvmMain.dependencies {
            // ViewModel.viewModelScope precisa do Main dispatcher no Compose Desktop.
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.11.0")
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
