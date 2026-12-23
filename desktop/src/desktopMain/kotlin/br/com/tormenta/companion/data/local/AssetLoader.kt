package br.com.tormenta.companion.data.local

import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import java.io.InputStream
import javax.imageio.ImageIO

/**
 * Carrega imagens empacotadas como recursos JVM comuns.
 * PNG/JPEG/GIF/BMP usam os leitores do Java; WebP é habilitado pelo plugin ImageIO do projeto.
 * Isso evita depender da classe Res gerada pelo plugin de recursos do Compose.
 */
object AssetLoader {
    init {
        // Registra também leitores adicionais fornecidos por dependências (como WebP).
        ImageIO.scanForPlugins()
    }

    fun imageBitmap(path: String): ImageBitmap? = runCatching {
        open(path).use { stream ->
            val image = ImageIO.read(stream)
                ?: error("O recurso '$path' não é uma imagem suportada.")
            image.toComposeImageBitmap()
        }
    }.onFailure { error ->
        System.err.println("[Tormenta Livros] Falha ao carregar imagem '$path': ${error.message}")
    }.getOrNull()

    private fun open(path: String): InputStream {
        val normalized = path.trimStart('/')
        val classLoaders = listOfNotNull(
            Thread.currentThread().contextClassLoader,
            AssetLoader::class.java.classLoader
        ).distinct()

        for (classLoader in classLoaders) {
            classLoader.getResourceAsStream(normalized)?.let { return it }
        }

        error("Recurso não encontrado no classpath: $normalized")
    }
}
