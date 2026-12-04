package com.moritosh.antora.preview

import com.intellij.openapi.application.PathManager
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/**
 * The bundled `antora-preview.js`, written to disk so Bun or Node can run it, with `pele.global.js`
 * beside it: the server serves Pele to the browser to draw Mermaid diagrams.
 */
object PreviewScript {
    private const val SCRIPT = "antora-preview.js"
    private val FILES = listOf(SCRIPT, "pele.global.js")

    /**
     * The script's path. Each version gets its own directory: Antora loads the script again as an
     * extension on every build, so a running server must keep seeing the copy it started with.
     */
    fun path(): Path {
        val contents = FILES.associateWith { name ->
            PreviewScript::class.java.getResourceAsStream("/antora-preview/$name")?.use { it.readBytes() }
                ?: throw PreviewException("$name is missing from the plugin")
        }
        val digest = MessageDigest.getInstance("SHA-256")
        contents.values.forEach(digest::update)
        val hash = digest.digest().take(6).joinToString("") { "%02x".format(it) }
        val dir = Path.of(PathManager.getSystemPath(), "antora-preview", hash)
        Files.createDirectories(dir)
        for ((name, bytes) in contents) {
            val target = dir.resolve(name)
            if (Files.isRegularFile(target)) continue
            val temp = Files.createTempFile(dir, "antora-preview", ".tmp")
            Files.write(temp, bytes)
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        }
        return dir.resolve(SCRIPT)
    }
}
