package ch.difty.kris

import ch.difty.kris.domain.RisRecord
import ch.difty.kris.domain.RisType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking

object KRisExtensionsSpec : DescribeSpec({

    val recordWithNewLines = listOf(
        "TY  - JOUR\n",
        "SP  - 2\n",
        "EP  - 28\n",
        "ER  - \n"
    )
    val recordWithoutNewLines = listOf(
        "TY  - JOUR",
        "SP  - 2",
        "EP  - 28",
        "ER  - "
    )

    describe("with a list of lines - each w/ new lines") {
        it("should extract startPage") {
            recordWithNewLines.toRisRecords().first().startPage shouldBe "2"
        }
        it("should extract endPage") {
            recordWithNewLines.toRisRecords().first().endPage shouldBe "28"
        }
    }

    val recordWithProblem = listOf(
        "TY  - FOO",
        "SP  - 2",
        "ER  - "
    )

    describe("with a flow of lines with a problem") {
        val results = runBlocking { recordWithProblem.asFlow().toRisImportResults().toList() }

        it("should extract startPage") { results.first().record.startPage shouldBe "2" }
        it("should report the problem") { results.first().problems.map { p -> p.rawValue } shouldBe listOf("FOO") }
    }

    describe("with a list of lines with a problem") {
        val results = recordWithProblem.toRisImportResults()

        it("should extract startPage") { results.first().record.startPage shouldBe "2" }
        it("should report the problem") { results.first().problems.map { p -> p.rawValue } shouldBe listOf("FOO") }
    }

    describe("with a sequence of lines with a problem") {
        val results = recordWithProblem.asSequence().toRisImportResults().toList()

        it("should extract startPage") { results.first().record.startPage shouldBe "2" }
        it("should report the problem") { results.first().problems.map { p -> p.rawValue } shouldBe listOf("FOO") }
    }

    describe("with a sequence of lines converted to records") {
        it("should read the lines in the calling thread, without coroutines") {
            val readingThreads = mutableSetOf<Thread>()
            val lines = recordWithoutNewLines.asSequence().onEach { readingThreads += Thread.currentThread() }

            lines.toRisRecords().toList()

            readingThreads shouldBe setOf(Thread.currentThread())
        }
        it("should read only as many lines as needed for the first record") {
            var linesRead = 0
            val lines = generateSequence { recordWithoutNewLines }.flatten().onEach { linesRead++ }

            lines.toRisRecords().first().startPage shouldBe "2"
            linesRead shouldBe recordWithoutNewLines.size
        }
    }

    describe("with a sequence of records converted to lines") {
        val record = RisRecord(type = RisType.JOUR, startPage = "2")

        it("should read the records in the calling thread, without coroutines") {
            val readingThreads = mutableSetOf<Thread>()
            val records = sequenceOf(record, record).onEach { readingThreads += Thread.currentThread() }

            records.toRisLines().toList()

            readingThreads shouldBe setOf(Thread.currentThread())
        }
        it("should read only as many records as needed for the first lines") {
            var recordsRead = 0
            val records = generateSequence { record }.onEach { recordsRead++ }

            records.toRisLines().take(3).toList() shouldBe
                listOf("TY  - JOUR", "SP  - 2", "ER  - ").map { it + System.lineSeparator() }
            recordsRead shouldBe 1
        }
    }

    describe("sequence variants with coroutine scope") {
        val extensions = Class.forName("ch.difty.kris.KRisExtensionsKt").declaredMethods
            .filter { method -> method.parameterTypes.contentEquals(arrayOf(Sequence::class.java, CoroutineScope::class.java)) }

        it("should be deprecated in favor of the variants without scope") {
            extensions.map { m -> m.name to m.getAnnotation(Deprecated::class.java)?.replaceWith?.expression }.toSet() shouldBe
                setOf("toRisRecords" to "this.toRisRecords()", "toRisLines" to "this.toRisLines()")
        }
        it("should announce the removal in 0.7.0") {
            extensions.forEach { m -> m.getAnnotation(Deprecated::class.java)?.message shouldContain "0.7.0" }
        }

        @Suppress("DEPRECATION")
        @OptIn(DelicateCoroutinesApi::class)
        it("should no longer use the scope but read the lines in the calling thread (fixed coroutine leak)") {
            val readingThreads = mutableSetOf<Thread>()
            val lines = recordWithoutNewLines.asSequence().onEach { readingThreads += Thread.currentThread() }

            lines.toRisRecords(GlobalScope).toList().first().startPage shouldBe "2"

            readingThreads shouldBe setOf(Thread.currentThread())
        }

        @Suppress("DEPRECATION")
        @OptIn(DelicateCoroutinesApi::class)
        it("should no longer use the scope but read the records in the calling thread (fixed coroutine leak)") {
            val readingThreads = mutableSetOf<Thread>()
            val records = sequenceOf(RisRecord(type = RisType.JOUR)).onEach { readingThreads += Thread.currentThread() }

            records.toRisLines(GlobalScope).toList().first() shouldBe "TY  - JOUR" + System.lineSeparator()

            readingThreads shouldBe setOf(Thread.currentThread())
        }
    }

    describe("with a list of lines - each w/o new lines") {
        it("should extract startPage") {
            recordWithoutNewLines.toRisRecords().first().startPage shouldBe "2"
        }
        it("should extract endPage") {
            recordWithoutNewLines.toRisRecords().first().endPage shouldBe "28"
        }
    }
})
