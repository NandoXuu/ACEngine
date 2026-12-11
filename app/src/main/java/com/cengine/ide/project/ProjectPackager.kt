package com.cengine.ide.project

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ProjectPackager {

    fun export(projectDirectory: File, outputDirectory: File): File {
        outputDirectory.mkdirs()
        val archive = File(outputDirectory, "${projectDirectory.name}.zip")
        ZipOutputStream(archive.outputStream().buffered()).use { zip ->
            projectDirectory.walkTopDown()
                .filter { it.isFile }
                .forEach { file ->
                    val relativePath = file.relativeTo(projectDirectory).invariantSeparatorsPath
                    zip.putNextEntry(ZipEntry("${projectDirectory.name}/$relativePath"))
                    file.inputStream().use { input -> input.copyTo(zip) }
                    zip.closeEntry()
                }
        }
        return archive
    }
}
