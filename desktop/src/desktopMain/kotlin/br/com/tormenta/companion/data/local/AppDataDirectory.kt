package br.com.tormenta.companion.data.local

import java.io.File

object AppDataDirectory {
    fun resolve(): File {
        val appData = System.getenv("APPDATA")
        val base = if (!appData.isNullOrBlank()) File(appData) else File(System.getProperty("user.home"))
        val legacy = File(base, "TormentaCompanion")
        val current = File(base, "TormentaLivros")

        // Migra os dados da versão anterior uma única vez, preservando livros e sessão.
        if (!current.exists() && legacy.exists()) {
            runCatching { legacy.copyRecursively(current, overwrite = false) }
        }
        return current.apply { mkdirs() }
    }
}
