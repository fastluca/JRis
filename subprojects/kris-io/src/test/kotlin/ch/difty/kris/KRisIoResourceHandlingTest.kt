package ch.difty.kris

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Files
import java.nio.file.Path

/**
 * KRis closes what it opens itself (file, path) and leaves open what the caller passes in (reader, input stream).
 *
 * Open files are detected via the file descriptors of the process in `/proc/self/fd` (Linux only, skipped elsewhere).
 */
internal class KRisIoResourceHandlingTest {

    @TempDir
    lateinit var dir: Path

    private lateinit var file: File

    @BeforeEach
    fun setUp() {
        assumeTrue(File(PROC_FD).isDirectory, "requires $PROC_FD")
        file = dir.resolve("import.ris").toFile().apply { writeText("TY  - JOUR\nER  - \n") }
    }

    @Test
    fun process_fromFile_closesTheFile() {
        KRisIO.process(file)
        openDescriptorsTo(file) shouldBe 0
    }

    @Test
    fun process_fromPath_closesTheFile() {
        KRisIO.process(file.path)
        openDescriptorsTo(file) shouldBe 0
    }

    @Suppress("DEPRECATION")
    @Test
    fun processToStream_fromFile_closesTheFile() {
        KRisIO.processToStream(file)
        openDescriptorsTo(file) shouldBe 0
    }

    @Suppress("DEPRECATION")
    @Test
    fun processToStream_fromPath_closesTheFile() {
        KRisIO.processToStream(file.path)
        openDescriptorsTo(file) shouldBe 0
    }

    @Test
    fun processWithProblems_fromFile_closesTheFile() {
        KRisIO.processWithProblems(file)
        openDescriptorsTo(file) shouldBe 0
    }

    @Test
    fun processWithProblems_fromPath_closesTheFile() {
        KRisIO.processWithProblems(file.path)
        openDescriptorsTo(file) shouldBe 0
    }

    @Test
    fun processToLazyStreamWithProblems_fromFile_closesTheFileWhenTheStreamIsClosed() {
        KRisIO.processToLazyStreamWithProblems(file).use { stream ->
            stream.findFirst()
            openDescriptorsTo(file) shouldBe 1
        }
        openDescriptorsTo(file) shouldBe 0
    }

    @Test
    fun processToLazyStreamWithProblems_fromPath_closesTheFileWhenTheStreamIsClosed() {
        KRisIO.processToLazyStreamWithProblems(file.path).use { stream ->
            stream.findFirst()
            openDescriptorsTo(file) shouldBe 1
        }
        openDescriptorsTo(file) shouldBe 0
    }

    @Test
    fun processToLazyStream_fromFile_closesTheFileWhenTheStreamIsClosed() {
        KRisIO.processToLazyStream(file).use { stream ->
            stream.findFirst()
            openDescriptorsTo(file) shouldBe 1
        }
        openDescriptorsTo(file) shouldBe 0
    }

    @Test
    fun processToLazyStream_fromPath_closesTheFileWhenTheStreamIsClosed() {
        KRisIO.processToLazyStream(file.path).use { stream ->
            stream.findFirst()
            openDescriptorsTo(file) shouldBe 1
        }
        openDescriptorsTo(file) shouldBe 0
    }

    private fun openDescriptorsTo(file: File): Int {
        val target = file.toPath().toRealPath()
        return File(PROC_FD).listFiles().orEmpty().count { fd ->
            runCatching { Files.readSymbolicLink(fd.toPath()) == target }.getOrDefault(false)
        }
    }

    private companion object {
        const val PROC_FD = "/proc/self/fd"
    }
}
