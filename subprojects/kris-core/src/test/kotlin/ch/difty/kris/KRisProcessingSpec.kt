package ch.difty.kris

import ch.difty.kris.RisImportProblem.Kind.INVALID_VALUE
import ch.difty.kris.RisImportProblem.Kind.ORPHAN_LINE
import ch.difty.kris.RisImportProblem.Kind.TRUNCATED
import ch.difty.kris.RisImportProblem.Kind.UNKNOWN_TAG
import ch.difty.kris.RisImportProblem.Kind.UNTERMINATED_RECORD
import ch.difty.kris.RisImportProblem.Severity.ERROR
import ch.difty.kris.RisImportProblem.Severity.WARNING
import ch.difty.kris.domain.RisRecord
import ch.difty.kris.domain.RisType
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking

/** UTF-8 byte order mark (BOM), an invisible character some exporters put at the start of a file. */
private const val BYTE_ORDER_MARK = "\uFEFF"

@Suppress("SpellCheckingInspection", "S1192")
object KRisProcessingSpec : DescribeSpec({

    describe("with RIS file as list of strings") {
        val type = "JOUR"
        val author = "Shannon, Claude E."
        val pubYear = "1948/07//"
        val title = "A Mathematical Theory of Communication"
        val journalTitle = "Bell System Technical Journal"
        val startPage = "379"
        val endPage = "423"
        val volume = "27"

        // example from wikipedia (https://en.wikipedia.org/wiki/RIS_(file_format))
        val lines = listOf(
            "TY  - $type",
            "AU  - $author",
            "PY  - $pubYear",
            "TI  - $title",
            "T2  - $journalTitle",
            "SP  - $startPage",
            "EP  - $endPage",
            "VL  - $volume",
            "ER  - "
        )
        describe("representing a single record") {
            val risRecords = runBlocking { KRis.process(lines.asFlow()).toList() }

            it("should be parsed into one single RisRecord") { risRecords shouldHaveSize 1 }
            it("should have the reference type $type") { risRecords.first().type shouldBe RisType.JOUR }
            it("should have single author") { risRecords.first().authors shouldHaveSize 1 }
            it("should have author $author") { risRecords.first().authors.first() shouldBe author }
            it("should have publication year $pubYear") { risRecords.first().publicationYear shouldBe pubYear }
            it("should have title $title") { risRecords.first().title shouldBe title }
            it("should have secondary/journal title $journalTitle") {
                risRecords.first().secondaryTitle shouldBe journalTitle
            }
            it("should have start page $startPage") { risRecords.first().startPage shouldBe startPage }
            it("should have end page $endPage") { risRecords.first().endPage shouldBe endPage }
            it("should have volume $volume") { risRecords.first().volumeNumber shouldBe volume }
        }

        describe("representing two records") {
            val twoRecordLines = lines + lines
            it("should be parsed into two individual RisRecord") {
                runBlocking { KRis.process(twoRecordLines.asFlow()).toList() shouldHaveSize 2 }
            }
        }
    }

    describe("with invalid ris tags") {
        val lines = listOf(
            "XX  - flkjsdf",
            "XX  - skjd"
        )

        it("should throw") {
            shouldThrow<KRisException> {
                KRis.process(lines.asFlow()).toList()
            }
        }
    }

    describe("with invalid ris tag after valid tag and empty line") {
        val lines = listOf(
            "TY  - JOUR",
            "",
            "XX  - foo",
            "ER  - "
        )

        it("should throw with line number, tag and raw value in message") {
            shouldThrow<KRisException> {
                KRis.process(lines.asFlow()).toList()
            }.message shouldBe "Unable to parse tag 'XX' in line 3: 'foo'"
        }
    }

    describe("with invalid reference type") {
        val lines = listOf(
            "TY  - FOO",
            "ER  - "
        )

        it("should throw KRisException with line number, tag and raw value in message") {
            shouldThrow<KRisException> {
                KRis.process(lines.asFlow()).toList()
            }.message shouldBe "Unable to parse value of tag 'TY' in line 1: 'FOO'"
        }

        it("should throw KRisException providing the problem") {
            shouldThrow<KRisException> {
                KRis.process(lines.asFlow()).toList()
            }.problem shouldBe RisImportProblem(INVALID_VALUE, 1, "TY", "FOO", "Unable to parse value of tag 'TY' in line 1")
        }
    }

    describe("with whitespace-only line") {
        val lines = listOf("TY  - JOUR", "          ", "ER  - ")

        it("should treat it as empty line") {
            runBlocking { KRis.process(lines.asFlow()).toList() }.first().type shouldBe RisType.JOUR
        }
    }

    describe("with UTF-8 byte order mark at the start of the first line") {
        val lines = listOf("${BYTE_ORDER_MARK}TY  - JOUR", "ER  - ")

        it("should ignore the byte order mark") {
            runBlocking { KRis.process(lines.asFlow()).toList() }.first().type shouldBe RisType.JOUR
        }
    }

    describe("with continuation line starting with ER") {
        val lines = listOf("TY  - JOUR", "AB  - Red blood cells.", "ERythrocytes are red.", "TI  - title", "ER  - ")

        it("should not end the record early") {
            val records = runBlocking { KRis.process(lines.asFlow()).toList() }
            records shouldHaveSize 1
            records.first().title shouldBe "title"
        }
    }

    describe("with end of record tag without trailing blank") {
        val lines = listOf("TY  - JOUR", "ER  -", "TY  - BOOK", "ER  -")

        it("should end the record") {
            runBlocking { KRis.process(lines.asFlow()).toList() }.map { it.type } shouldBe
                listOf(RisType.JOUR, RisType.BOOK)
        }
    }

    describe("with invalid ris tag and long raw value") {
        val longValue = "x".repeat(300)
        val lines = listOf("XX  - $longValue")
        val exception = shouldThrow<KRisException> { KRis.process(lines.asFlow()).toList() }

        it("should abbreviate the raw value in the message to 100 characters") {
            exception.message shouldBe "Unable to parse tag 'XX' in line 1: '${"x".repeat(100)}…'"
        }
        it("should provide the full raw value in the problem") {
            exception.problem?.rawValue shouldBe longValue
        }
    }

    describe("with value exceeding max length") {
        val tooLong = "x".repeat(256)
        val lines = listOf(
            "TY  - JOUR",
            "JO  - $tooLong",
            "ER  - "
        )
        val risRecords = runBlocking { KRis.process(lines.asFlow()).toList() }

        it("should silently truncate the value") {
            risRecords.first().periodicalNameFullFormatJO shouldBe "x".repeat(255)
        }
    }

    describe("processing with problems") {
        describe("with invalid reference type") {
            val lines = listOf(
                "TY  - FOO",
                "TI  - title",
                "ER  - "
            )
            val results = runBlocking { KRis.processWithProblems(lines.asFlow()).toList() }

            it("should emit one result") { results shouldHaveSize 1 }
            it("should leave the reference type unset") { results.first().record.type shouldBe null }
            it("should still parse the other tags") { results.first().record.title shouldBe "title" }
            it("should report the problem with the raw value") {
                results.first().problems shouldBe listOf(
                    RisImportProblem(INVALID_VALUE, 1, "TY", "FOO", "Unable to parse value of tag 'TY' in line 1")
                )
            }
        }

        describe("with unknown tag") {
            val lines = listOf(
                "TY  - JOUR",
                "XX  - foo",
                "TI  - title",
                "ER  - "
            )
            val results = runBlocking { KRis.processWithProblems(lines.asFlow()).toList() }

            it("should emit one result") { results shouldHaveSize 1 }
            it("should still parse the other tags") {
                results.first().record.type shouldBe RisType.JOUR
                results.first().record.title shouldBe "title"
            }
            it("should report the problem with the raw value") {
                results.first().problems shouldBe listOf(
                    RisImportProblem(UNKNOWN_TAG, 2, "XX", "foo", "Unable to parse tag 'XX' in line 2")
                )
            }
        }

        describe("with value exceeding max length") {
            val tooLong = "x".repeat(256)
            val lines = listOf(
                "TY  - JOUR",
                "JO  - $tooLong",
                "ER  - "
            )
            val results = runBlocking { KRis.processWithProblems(lines.asFlow()).toList() }

            it("should set the truncated value") {
                results.first().record.periodicalNameFullFormatJO shouldBe "x".repeat(255)
            }
            it("should report the problem with the full raw value") {
                results.first().problems shouldBe listOf(
                    RisImportProblem(
                        TRUNCATED, 2, "JO", tooLong,
                        "Value of tag 'JO' truncated to 255 characters in line 2"
                    )
                )
            }
        }

        describe("severity derived from kind") {
            it("should be ERROR for unknown tag and invalid value") {
                UNKNOWN_TAG.severity shouldBe ERROR
                INVALID_VALUE.severity shouldBe ERROR
            }
            it("should be WARNING for truncated value") {
                TRUNCATED.severity shouldBe WARNING
            }
            it("should be accessible on the problem") {
                RisImportProblem(TRUNCATED, 1, "JO", "x", "msg").severity shouldBe WARNING
            }
        }

        describe("with problems in two records") {
            val lines = listOf(
                "TY  - FOO",
                "ER  - ",
                "TY  - JOUR",
                "ER  - ",
                "TY  - BAR",
                "ER  - "
            )
            val results = runBlocking { KRis.processWithProblems(lines.asFlow()).toList() }

            it("should assign each problem to its record") {
                results.map { r -> r.problems.map { it.lineNumber } } shouldBe listOf(listOf(1), emptyList(), listOf(5))
            }
        }
    }

    describe("with RIS file with other fields") {
        val type = "JOUR"
        val miscellaneous1 = "1999"
        val abstract = "abstr line 1"
        val abstract2 = "abstr line 2"

        describe("with miscellaneous1 and abstract") {
            val lines = listOf(
                "TY  - $type",
                "M1  - $miscellaneous1",
                "AB  - $abstract",
                "ER  - "
            )
            val risRecords = runBlocking { KRis.process(lines.asFlow()).toList() }

            it("should be parsed into one single RisRecord") { risRecords shouldHaveSize 1 }
            it("should have the reference type $type") { risRecords.first().type shouldBe RisType.JOUR }
            it("should have number $miscellaneous1") {
                risRecords.first().miscellaneous1 shouldBe miscellaneous1
            }
            it("should have abstract $abstract") { risRecords.first().abstr shouldBe abstract }
        }

        describe("with number, abstract and some invalid tag thereafter") {
            val lines = listOf(
                "TY  - $type",
                "",
                "AB  - $abstract",
                "XX  - $abstract2",
                "ER  - "
            )
            it("should throw, as an unknown tag is not a continuation of the abstract") {
                shouldThrow<KRisException> {
                    KRis.process(lines.asFlow()).toList()
                }.problem?.kind shouldBe UNKNOWN_TAG
            }
            it("should keep the abstract when reporting problems") {
                val result = runBlocking { KRis.processWithProblems(lines.asFlow()).toList() }.first()
                result.record.abstr shouldBe abstract
                result.problems.map { p -> p.kind } shouldBe listOf(UNKNOWN_TAG)
            }
        }
    }

    describe("line numbers of records") {
        val lines = listOf(
            "",
            "TY  - JOUR",
            "ER  - ",
            "",
            "Header of some exporter",
            "TY  - BOOK",
            "AB  - x",
            "XX  - unknown",
            "ER  - ",
            "",
        )
        val results = runBlocking { KRis.processWithProblems(lines.asFlow()).toList() }

        it("should range from the first non-empty line to the end of record line") {
            results.map { r -> r.firstLineNumber..r.lastLineNumber } shouldBe listOf(2..3, 5..9)
        }
        it("should contain the line numbers of all problems of the record") {
            results.forEach { r ->
                r.problems.forEach { p -> (p.lineNumber in r.firstLineNumber..r.lastLineNumber) shouldBe true }
            }
        }
    }

    describe("with last record not terminated by ER") {
        val lines = listOf("TY  - JOUR", "ER  - ", "", "TY  - BOOK", "TI  - title", "", "")

        it("should deliver the record with a warning when reporting problems") {
            val last = runBlocking { KRis.processWithProblems(lines.asFlow()).toList() }.last()
            last.record.title shouldBe "title"
            last.firstLineNumber..last.lastLineNumber shouldBe 4..5
            last.problems shouldBe listOf(
                RisImportProblem(UNTERMINATED_RECORD, 5, "ER", "", "Record not terminated by ER in line 5")
            )
        }
        it("should deliver the record from a sequence") {
            lines.asSequence().toRisImportResults().last().problems.map { p -> p.kind } shouldBe
                listOf(UNTERMINATED_RECORD)
        }
        it("should deliver the record silently in strict mode") {
            runBlocking { KRis.process(lines.asFlow()).toList() }.map { it.type } shouldBe
                listOf(RisType.JOUR, RisType.BOOK)
        }
        it("should not deliver an additional record for trailing empty lines") {
            runBlocking { KRis.process(listOf("TY  - JOUR", "ER  - ", "", " ").asFlow()).toList() } shouldHaveSize 1
        }
    }

    describe("with record not terminated by ER before the next record") {
        val lines = listOf("TY  - JOUR", "TI  - first", "", "TY  - BOOK", "TI  - second", "ER  - ")

        it("should deliver both records, the first one with a warning, when reporting problems") {
            val results = runBlocking { KRis.processWithProblems(lines.asFlow()).toList() }
            results.map { r -> r.record.type to r.record.title } shouldBe
                listOf(RisType.JOUR to "first", RisType.BOOK to "second")
            results.map { r -> r.firstLineNumber..r.lastLineNumber } shouldBe listOf(1..2, 4..6)
            results.first().problems shouldBe listOf(
                RisImportProblem(UNTERMINATED_RECORD, 2, "ER", "", "Record not terminated by ER in line 2")
            )
            results.last().problems shouldBe emptyList()
        }
        it("should deliver both records silently in strict mode") {
            runBlocking { KRis.process(lines.asFlow()).toList() }.map { it.title } shouldBe listOf("first", "second")
        }
    }

    describe("with continuation lines") {
        fun resultOf(vararg lines: String) =
            runBlocking { KRis.processWithProblems(lines.asList().asFlow()).toList() }.first()

        it("should append continuation lines of the abstract with new line") {
            val result = resultOf("TY  - JOUR", "AB  - OBJECTIVE: a.", "METHODS: b.", "RESULTS: c.", "ER  - ")
            result.record.abstr shouldBe "OBJECTIVE: a.\nMETHODS: b.\nRESULTS: c."
            result.problems shouldBe emptyList()
        }
        it("should append a continuation line of the title") {
            resultOf("TY  - JOUR", "TI  - first part", "second part", "ER  - ").record.title shouldBe
                "first part\nsecond part"
        }
        it("should append short continuation lines unchanged") {
            resultOf("TY  - JOUR", "AB  - text", "end.", "  x", "ER  - ").record.abstr shouldBe "text\nend.\n  x"
        }
        it("should append a continuation line to the last element of a list tag") {
            resultOf("TY  - JOUR", "AU  - Doe, J.", "AU  - Roe,", "R.", "ER  - ").record.authors shouldBe
                listOf("Doe, J.", "Roe,\nR.")
        }
        it("should report a continuation line of the reference type as invalid value") {
            resultOf("TY  - JOUR", "continued", "ER  - ").problems.map { p -> p.kind } shouldBe listOf(INVALID_VALUE)
        }
        it("should truncate a continued value exceeding max length") {
            val result = resultOf("TY  - JOUR", "JO  - ${"x".repeat(250)}", "y".repeat(10), "ER  - ")
            result.record.periodicalNameFullFormatJO shouldBe "x".repeat(250) + "\n" + "y".repeat(4)
            result.problems.map { p -> p.kind } shouldBe listOf(TRUNCATED)
        }
        it("should report a line before the first tag as orphan line") {
            resultOf("Exported by some tool", "TY  - JOUR", "ER  - ").problems shouldBe listOf(
                RisImportProblem(ORPHAN_LINE, 1, "", "Exported by some tool", "Unable to assign line to a tag in line 1")
            )
        }
        it("should throw on a line before the first tag in strict mode") {
            shouldThrow<KRisException> {
                KRis.process(listOf("Exported by some tool", "TY  - JOUR", "ER  - ").asFlow()).toList()
            }.problem?.kind shouldBe ORPHAN_LINE
        }
        it("should not throw on continuation lines in strict mode") {
            val lines = listOf("TY  - JOUR", "TI  - first part", "second part", "ER  - ")
            runBlocking { KRis.process(lines.asFlow()).toList() }.first().title shouldBe "first part\nsecond part"
        }
        it("should import an exported multi-line value unchanged") {
            val record = RisRecord(type = RisType.JOUR, abstr = "OBJECTIVE: a.\nMETHODS: b.")
            KRis.processList(KRis.buildFromList(listOf(record))).first().abstr shouldBe record.abstr
        }
    }
})
