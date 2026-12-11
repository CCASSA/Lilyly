package com.lilyly.app

import java.io.File
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

private const val dayMillis=24L*60*60*1000
private val backupStage = Regex("(backup|restore|scrapbook-stage)-[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")
private val exportStage = Regex("""(reading-selection-[0-9]+\.json|reading-copy-[0-9]+\.pdf|visual-scrapbook-[0-9]+\.pdf|reading-image-[0-9]+\.tmp|inspiration-[0-9]+\.image)""")

/** Sweep only files made by these flows, never records or media in filesDir. */
internal fun clearStaleExportCache(cache: File, now: Long = System.currentTimeMillis()) {
    cache.listFiles()?.forEach { file ->
        val path=file.toPath()
        runCatching {
            val attributes=Files.readAttributes(path,BasicFileAttributes::class.java,NOFOLLOW_LINKS)
            val modified=attributes.lastModifiedTime().toMillis()
            if(modified<=0 || modified>=now-dayMillis) return@runCatching
            if(attributes.isRegularFile && exportStage.matches(file.name)) Files.deleteIfExists(path)
            else if(attributes.isDirectory && backupStage.matches(file.name)) {
                Files.walkFileTree(path,object : SimpleFileVisitor<Path>() {
                    override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                        Files.deleteIfExists(file)
                        return FileVisitResult.CONTINUE
                    }
                    override fun postVisitDirectory(dir: Path, exc: java.io.IOException?): FileVisitResult {
                        if(exc!=null)throw exc
                        Files.deleteIfExists(dir)
                        return FileVisitResult.CONTINUE
                    }
                })
            }
        }
    }
}
