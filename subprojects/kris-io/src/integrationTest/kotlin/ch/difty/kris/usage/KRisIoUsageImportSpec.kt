@file:Suppress("DEPRECATION") // tests the deprecated processToStream variants on purpose

package ch.difty.kris.usage

import ch.difty.kris.RisImportResult
import ch.difty.kris.accept
import ch.difty.kris.domain.RisRecord
import ch.difty.kris.domain.RisType
import ch.difty.kris.process
import ch.difty.kris.processToLazyStream
import ch.difty.kris.processToStream
import ch.difty.kris.processToLazyStreamWithProblems
import ch.difty.kris.processWithProblems
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object KRisIoUsageImportSpec : DescribeSpec({

    describe("importing from file") {
        val file = withContext(Dispatchers.IO) {
            File.createTempFile("kris1", null, null)
        }.also {
            it.accept(listOf(RisRecord(type = RisType.JOUR)))
            it.deleteOnExit()
        }

        describe("list methods") {
            it("can read from File") {
                file.process() shouldHaveSize 1
            }

            it("can read from Reader") {
                val bufferedReader = file.bufferedReader()
                bufferedReader.process() shouldHaveSize 1
            }

            it("can read from stream") {
                val inputStream = file.inputStream()
                inputStream.process() shouldHaveSize 1
            }

            it("can read from path") {
                val path = file.path
                path.process() shouldHaveSize 1
            }
        }

        describe("lazy stream variants") {
            it("can read from File") { file.processToLazyStream().use { it.toList() } shouldHaveSize 1 }
            it("can read from Reader") { file.bufferedReader().use { it.processToLazyStream().toList() } shouldHaveSize 1 }
            it("can read from stream") { file.inputStream().use { it.processToLazyStream().toList() } shouldHaveSize 1 }
            it("can read from path") { file.path.processToLazyStream().use { it.toList() } shouldHaveSize 1 }
        }

        describe("toStream variants - usually more used from java") {
            it("can read from File") {
                file.processToStream().toList() shouldHaveSize 1
            }

            it("can read from Reader") {
                val bufferedReader = file.bufferedReader()
                bufferedReader.processToStream().toList() shouldHaveSize 1
            }

            it("can read from stream") {
                val inputStream = file.inputStream()
                inputStream.processToStream().toList() shouldHaveSize 1
            }

            it("can read from path") {
                val path = file.path
                path.processToStream().toList() shouldHaveSize 1
            }
        }
    }

    describe("importing from file with problems") {
        val file = withContext(Dispatchers.IO) {
            File.createTempFile("kris4", null, null)
        }.also {
            it.writeText("TY  - FOO\nTI  - title\nER  - \n")
            it.deleteOnExit()
        }
        val expected = listOf(listOf("FOO"))
        fun List<RisImportResult>.rawValues() = map { r -> r.problems.map { p -> p.rawValue } }

        describe("list methods") {
            it("can read from File") { file.processWithProblems().rawValues() shouldBe expected }
            it("can read from Reader") { file.bufferedReader().processWithProblems().rawValues() shouldBe expected }
            it("can read from stream") { file.inputStream().processWithProblems().rawValues() shouldBe expected }
            it("can read from path") { file.path.processWithProblems().rawValues() shouldBe expected }
        }

        describe("toStream variants") {
            it("can read from File") {
                file.processToLazyStreamWithProblems().toList().rawValues() shouldBe expected
            }
            it("can read from Reader") {
                file.bufferedReader().processToLazyStreamWithProblems().toList().rawValues() shouldBe expected
            }
            it("can read from stream") {
                file.inputStream().processToLazyStreamWithProblems().toList().rawValues() shouldBe expected
            }
            it("can read from path") {
                file.path.processToLazyStreamWithProblems().toList().rawValues() shouldBe expected
            }
        }
    }
})
