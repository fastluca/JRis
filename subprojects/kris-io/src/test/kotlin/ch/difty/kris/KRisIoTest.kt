package ch.difty.kris

import ch.difty.kris.domain.RisRecord
import ch.difty.kris.domain.RisType
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.Reader
import java.io.StringReader
import java.io.Writer

internal class KRisIoTest {

    @Test
    internal fun givenTwoRisRecords_when_exporting_areWrittenTwoWriter(): Unit = runTest {
        val records = listOf(
            RisRecord(type = RisType.BOOK, authors = mutableListOf("Bond J."), publicationYear = "1922"),
            RisRecord(type = RisType.JOUR, authors = mutableListOf("No Dr."), publicationYear = "1962"),
        )
        val writer = mockk<Writer> {
            every { write(any<String>()) } returns Unit
            every { close() } returns Unit
        }

        KRisIO.export(records, writer = writer)

        verify { writer.write("TY  - BOOK\n") }
        verify { writer.write("AU  - Bond J.\n") }
        verify { writer.write("PY  - 1922\n") }
        verify { writer.write("TY  - JOUR\n") }
        verify { writer.write("AU  - No Dr.\n") }
        verify { writer.write("PY  - 1962\n") }
        verify { writer.write("ER  - \n") }
    }

    @Test
    internal fun givenReaderFailingAfterFirstRecord_whenStreamingWithProblems_firstRecordIsAvailable() {
        KRisIO.processToLazyStreamWithProblems(FailingAfterFirstRecordReader()).use { stream ->
            stream.findFirst().get().record.type shouldBe RisType.JOUR
        }
    }

    @Test
    internal fun givenReaderFailingAfterFirstRecord_whenLazyStreaming_firstRecordIsAvailable() {
        KRisIO.processToLazyStream(FailingAfterFirstRecordReader()).use { stream ->
            stream.findFirst().get().type shouldBe RisType.JOUR
        }
    }

    @Test
    internal fun givenInvalidTagInSecondRecord_whenLazyStreaming_throwsWhileConsuming() {
        val stream = KRisIO.processToLazyStream(StringReader("TY  - JOUR\nER  - \nXX  - bad\nER  - \n"))

        stream.iterator().let { records ->
            records.next().type shouldBe RisType.JOUR
            shouldThrow<KRisException> { records.next() }
        }
    }

    @Test
    internal fun whenClosingLazyStream_callersReaderIsNotClosed() {
        val reader = CloseTrackingReader("TY  - JOUR\nER  - \n")

        KRisIO.processToLazyStream(reader).close()

        reader.closed shouldBe false
    }

    @Test
    internal fun whenClosingStreamWithProblems_callersReaderIsNotClosed() {
        val reader = CloseTrackingReader("TY  - JOUR\nER  - \n")

        KRisIO.processToLazyStreamWithProblems(reader).close()

        reader.closed shouldBe false
    }

    @Test
    internal fun whenProcessingWithProblems_callersReaderIsNotClosed() {
        val reader = CloseTrackingReader("TY  - JOUR\nER  - \n")

        KRisIO.processWithProblems(reader)

        reader.closed shouldBe false
    }

    @Test
    internal fun whenProcessingWithProblemsFromInputStream_callersInputStreamIsNotClosed() {
        val inputStream = CloseTrackingInputStream("TY  - JOUR\nER  - \n".toByteArray())

        KRisIO.processWithProblems(inputStream)

        inputStream.closed shouldBe false
    }

    private class CloseTrackingReader(content: String) : StringReader(content) {
        var closed = false
        override fun close() {
            closed = true
            super.close()
        }
    }

    private class CloseTrackingInputStream(content: ByteArray) : ByteArrayInputStream(content) {
        var closed = false
        override fun close() {
            closed = true
            super.close()
        }
    }

    /** Delivers one complete record, then fails - proving that later lines are only read on demand. */
    private class FailingAfterFirstRecordReader : Reader() {
        private val delegate = StringReader("TY  - JOUR\nER  - \n")

        override fun read(cbuf: CharArray, off: Int, len: Int): Int =
            delegate.read(cbuf, off, len).takeIf { it != -1 } ?: throw IOException("read beyond first record")

        override fun close() = delegate.close()
    }
}
