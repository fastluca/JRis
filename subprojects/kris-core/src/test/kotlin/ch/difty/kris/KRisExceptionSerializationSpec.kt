package ch.difty.kris

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.io.ObjectStreamClass

object KRisExceptionSerializationSpec : DescribeSpec({

    describe("serialization of KRisException with problem") {
        val problem = RisImportProblem(
            RisImportProblem.Kind.UNKNOWN_TAG, 3, "XY", "foo", "Unable to parse tag 'XY' in line 3"
        )

        it("should survive a round trip including the problem") {
            val bytes = ByteArrayOutputStream().also { out ->
                ObjectOutputStream(out).use { it.writeObject(KRisException("m", problem)) }
            }.toByteArray()

            val read = ObjectInputStream(bytes.inputStream()).use { it.readObject() } as KRisException

            read.message shouldBe "m"
            read.problem shouldBe problem
        }

        it("should declare an explicit serialVersionUID for RisImportProblem") {
            ObjectStreamClass.lookup(RisImportProblem::class.java).serialVersionUID shouldBe 1L
        }

        it("should declare an explicit serialVersionUID for KRisException") {
            ObjectStreamClass.lookup(KRisException::class.java).serialVersionUID shouldBe 1L
        }
    }
})
