package ch.difty.kris.usage

import ch.difty.kris.KRisIO
import ch.difty.kris.RisImportResult
import ch.difty.kris.accept
import ch.difty.kris.domain.RisRecord
import ch.difty.kris.domain.RisType
import ch.difty.kris.process
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object KRisIoUsageSpec : DescribeSpec({

    describe("importing from file") {
        val file = withContext(Dispatchers.IO) {
            File.createTempFile("kris1", null, null)
        }.apply {
            accept(listOf(RisRecord(type = RisType.JOUR)))
            deleteOnExit()
        }

        it("can read from File") {
            KRisIO.process(file) shouldHaveSize 1
        }

        it("can read from Path") {
            KRisIO.process(file.path) shouldHaveSize 1
        }

        it("can read from InputStream") {
            KRisIO.process(file.inputStream()) shouldHaveSize 1
        }

        it("can read from File") {
            file.process() shouldHaveSize 1
        }

        it("can read from Reader") {
            file.bufferedReader().process() shouldHaveSize 1
        }

        it("can read from stream") {
            file.inputStream().process() shouldHaveSize 1
        }

        it("can read from path") {
            file.path.process() shouldHaveSize 1
        }
    }

    describe("importing from file with problems") {
        val file = withContext(Dispatchers.IO) {
            File.createTempFile("kris3", null, null)
        }.apply {
            writeText("TY  - FOO\nTI  - title\nER  - \n")
            deleteOnExit()
        }
        val rawValuesOf: (List<RisImportResult>) -> List<List<String>> =
            { results -> results.map { r -> r.problems.map { p -> p.rawValue } } }

        it("can read from Reader") {
            rawValuesOf(KRisIO.processWithProblems(file.bufferedReader())) shouldBe listOf(listOf("FOO"))
        }

        it("can read from File") {
            rawValuesOf(KRisIO.processWithProblems(file)) shouldBe listOf(listOf("FOO"))
        }

        it("can read from Path") {
            rawValuesOf(KRisIO.processWithProblems(file.path)) shouldBe listOf(listOf("FOO"))
        }

        it("can read from InputStream") {
            rawValuesOf(KRisIO.processWithProblems(file.inputStream())) shouldBe listOf(listOf("FOO"))
        }

        it("can read from Reader to stream") {
            rawValuesOf(KRisIO.processToLazyStreamWithProblems(file.bufferedReader()).toList()) shouldBe
                listOf(listOf("FOO"))
        }

        it("can read from File to stream") {
            rawValuesOf(KRisIO.processToLazyStreamWithProblems(file).toList()) shouldBe listOf(listOf("FOO"))
        }

        it("can read from Path to stream") {
            rawValuesOf(KRisIO.processToLazyStreamWithProblems(file.path).toList()) shouldBe listOf(listOf("FOO"))
        }

        it("can read from InputStream to stream") {
            rawValuesOf(KRisIO.processToLazyStreamWithProblems(file.inputStream()).toList()) shouldBe
                listOf(listOf("FOO"))
        }
    }

    describe("exporting into file") {
        val file = withContext(Dispatchers.IO) {
            File.createTempFile("kris2", null, null)
        }.apply { deleteOnExit() }

        val customSort = listOf("AB")

        describe("with fields in natural order") {
            val records = listOf(
                RisRecord(
                    type = RisType.ABST,
                    miscellaneous3 = "tow",
                    abstr = "abstr",
                    language = "lang",
                    databaseProvider = "dp"
                )
            )

            it("can write to File") {
                file.accept(records)
                file.path.process() shouldHaveSize records.size
            }

            it("can write to File with custom sort") {
                file.accept(records, customSort)
                file.path.process() shouldHaveSize records.size
            }

            it("can write to writer") {
                file.bufferedWriter().accept(records)
                file.path.process() shouldHaveSize records.size
            }

            it("can write to writer with custom sort") {
                file.bufferedWriter().accept(records, customSort)
                file.path.process() shouldHaveSize records.size
            }

            it("can write to stream") {
                file.outputStream().accept(records)
                file.path.process() shouldHaveSize records.size
            }

            it("can write to stream with custom sort") {
                file.outputStream().accept(records, customSort)
                file.path.process() shouldHaveSize records.size
            }

            it("can read from path") {
                file.path.accept(records)
                file.path.process() shouldHaveSize records.size
            }

            it("can read from path with custom sort") {
                file.path.accept(records, customSort)
                file.path.process() shouldHaveSize records.size
            }

            describe("without explicit sort") {
                it("writes TY first, EL last and remainder alphabetically") {
                    file.path.accept(records)
                    val fileContent = file.readText()
                    fileContent shouldBe """TY  - ABST
                    |AB  - abstr
                    |DP  - dp
                    |LA  - lang
                    |M3  - tow
                    |ER  - 
                    |""".trimMargin()
                }
            }

            describe("with explicit sort") {
                it("writes TY first, EL last, then according to sort and remainder alphabetically") {
                    file.path.accept(records, listOf("M3", "AB"))
                    val fileContent = file.readText()
                    fileContent shouldBe """TY  - ABST
                    |M3  - tow
                    |AB  - abstr
                    |DP  - dp
                    |LA  - lang
                    |ER  - 
                    |""".trimMargin()
                }
            }
        }
    }
})
