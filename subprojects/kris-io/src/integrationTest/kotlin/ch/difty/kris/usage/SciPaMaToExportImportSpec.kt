package ch.difty.kris.usage

import ch.difty.kris.KRisIO
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import java.io.File

private const val FILE_PATH = "src/integrationTest/resources/scipamato-export.ris"

/**
 * Re-importing an export of SciPaMaTo (a client of KRis), containing structured multi-line abstracts.
 */
object SciPaMaToExportImportSpec : DescribeSpec({

    val results = KRisIO.processWithProblems(File(FILE_PATH))

    it("should import all six records") { results shouldHaveSize 6 }

    it("should import without problems") { results.flatMap { r -> r.problems } shouldBe emptyList() }

    it("should provide the line range of each record") {
        results.map { r -> r.firstLineNumber..r.lastLineNumber } shouldBe
            listOf(1..20, 22..58, 60..82, 84..106, 108..132, 134..151)
    }

    it("should keep the structured abstract with its sections on separate lines") {
        val abstractLines = results[2].record.abstr!!.lines()
        abstractLines shouldHaveSize 4
        abstractLines[0] shouldStartWith "OBJECTIVE: "
        abstractLines[1] shouldStartWith "METHODS: "
        abstractLines[2] shouldStartWith "RESULTS: "
        abstractLines[3] shouldStartWith "CONCLUSION: "
    }
})
