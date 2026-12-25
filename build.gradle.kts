plugins {
    kotlin("multiplatform") version "2.5.0" apply false
    kotlin("plugin.serialization") version "2.5.0" apply false
    id("org.jetbrains.compose") version "1.13.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
    id("com.android.kotlin.multiplatform.library") version "9.3.1" apply false
    id("com.android.application") version "9.3.1" apply false
}

// Gera EXE e APK e reúne os dois artefatos na pasta dist/.
// Os arquivos são localizados somente DEPOIS que as tarefas de empacotamento
// terminam. Isso evita procurar o EXE durante a montagem do grafo de tarefas.
tasks.register("packageAll") {
    group = "distribution"
    description = "Gera o instalador EXE e o APK Android e reúne ambos em dist/."

    dependsOn(":desktop:packageExe", ":androidApp:assembleDebug")

    doLast {
        fun localizarArquivo(pasta: java.io.File, extensao: String): java.io.File {
            if (!pasta.isDirectory) {
                throw org.gradle.api.GradleException(
                    "A pasta de saída não existe: ${pasta.absolutePath}"
                )
            }

            return pasta.walkTopDown()
                .filter { it.isFile && it.extension.equals(extensao, ignoreCase = true) }
                .maxByOrNull { it.lastModified() }
                ?: throw org.gradle.api.GradleException(
                    "Nenhum arquivo .$extensao foi encontrado em: ${pasta.absolutePath}. " +
                        "Verifique se a tarefa de empacotamento terminou corretamente."
                )
        }

        val pastaExe = project(":desktop").layout.buildDirectory
            .dir("compose/binaries/main/exe").get().asFile
        val pastaApk = project(":androidApp").layout.buildDirectory
            .dir("outputs/apk/debug").get().asFile

        // A descoberta ocorre em doLast, após :desktop:packageExe e
        // :androidApp:assembleDebug, portanto os arquivos já devem existir.
        val exe = localizarArquivo(pastaExe, "exe")
        val apk = localizarArquivo(pastaApk, "apk")

        val pastaDist = layout.projectDirectory.dir("dist").asFile
        if (!pastaDist.exists() && !pastaDist.mkdirs()) {
            throw org.gradle.api.GradleException(
                "Não foi possível criar a pasta de distribuição: ${pastaDist.absolutePath}"
            )
        }

        val exeDestino = pastaDist.resolve("Tormenta-Livros-Windows-Setup.exe")
        val apkDestino = pastaDist.resolve("Tormenta-Livros-Android-debug.apk")

        // Só substitui os dois nomes gerenciados pelo projeto. Outros arquivos
        // que o usuário tenha colocado em dist/ são preservados.
        exe.copyTo(exeDestino, overwrite = true)
        apk.copyTo(apkDestino, overwrite = true)

        logger.lifecycle("EXE copiado: ${exeDestino.absolutePath}")
        logger.lifecycle("APK copiado: ${apkDestino.absolutePath}")

        // Limpa versões anteriores somente nas pastas de saída próprias do
        // Gradle, preservando o arquivo escolhido e outros tipos de pacote.
        fun removerExecutaveisAntigos(pasta: java.io.File, extensao: String, atual: java.io.File) {
            val arquivoAtual = atual.canonicalFile
            pasta.walkTopDown()
                .filter { it.isFile && it.extension.equals(extensao, ignoreCase = true) }
                .filter { it.canonicalFile != arquivoAtual }
                .forEach { antigo ->
                    if (antigo.delete()) {
                        logger.lifecycle("Versão antiga removida: ${antigo.name}")
                    } else {
                        logger.warn("Não foi possível remover: ${antigo.absolutePath}")
                    }
                }
        }

        removerExecutaveisAntigos(pastaExe, "exe", exe)
        removerExecutaveisAntigos(pastaApk, "apk", apk)

        logger.lifecycle("Pacote completo disponível em: ${pastaDist.absolutePath}")
    }
}
