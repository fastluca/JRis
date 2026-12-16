package ch.difty.kris.domain

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe

object RisRecordTagValuesSpec : DescribeSpec({

    describe("tagValues") {

        it("should be empty if nothing is set") {
            RisRecord().tagValues().shouldBeEmpty()
        }

        describe("with some values set") {
            val record = RisRecord(
                type = RisType.JOUR,
                title = "title",
                abstr = "  ",
                authors = mutableListOf("Doe, J."),
                keywords = mutableListOf(),
            )
            val tagValues = record.tagValues()

            it("should contain the tags with a value in the order of RisTag") {
                tagValues.keys.toList() shouldBe listOf(RisTag.TY, RisTag.AU, RisTag.TI)
            }
            it("should contain the values") {
                tagValues.values.toList() shouldBe listOf(RisType.JOUR, listOf("Doe, J."), "title")
            }
            it("should not allow modifying the map") {
                @Suppress("UNCHECKED_CAST")
                shouldThrow<UnsupportedOperationException> {
                    (tagValues as MutableMap<RisTag, Any>)[RisTag.AB] = "x"
                }
            }
            it("should not allow modifying the lists") {
                @Suppress("UNCHECKED_CAST")
                shouldThrow<UnsupportedOperationException> {
                    (tagValues.getValue(RisTag.AU) as MutableList<String>).add("Roe, R.")
                }
            }
            it("should not reflect later changes of the record lists") {
                record.authors.add("Roe, R.")
                tagValues.getValue(RisTag.AU) shouldBe listOf("Doe, J.")
            }
        }
    }
})
