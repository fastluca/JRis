package ch.difty.kris

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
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

    describe("with a list of lines - each w/o new lines") {
        it("should extract startPage") {
            recordWithoutNewLines.toRisRecords().first().startPage shouldBe "2"
        }
        it("should extract endPage") {
            recordWithoutNewLines.toRisRecords().first().endPage shouldBe "28"
        }
    }
})
