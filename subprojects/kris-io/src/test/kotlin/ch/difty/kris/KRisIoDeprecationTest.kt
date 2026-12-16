package ch.difty.kris

import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.Test

/**
 * The non-lazy `processToStream` variants are deprecated in favor of `processToLazyStream`,
 * with a replacement IntelliJ can apply as quick fix. They are removed in 0.7.0.
 */
internal class KRisIoDeprecationTest {

    @Test
    fun krisIoProcessToStream_isDeprecatedInFavorOfProcessToLazyStream() {
        val deprecations = deprecationsOf(KRisIO::class.java, "processToStream")

        deprecations.map { it.replaceWith.expression } shouldContainExactlyInAnyOrder listOf(
            "processToLazyStream(reader)",
            "processToLazyStream(file)",
            "processToLazyStream(filePath)",
            "processToLazyStream(inputStream)",
        )
        deprecations.forEach { it.message shouldContain "0.7.0" }
    }

    @Test
    fun processToStreamExtensions_areDeprecatedInFavorOfProcessToLazyStream() {
        val deprecations = deprecationsOf(Class.forName("ch.difty.kris.ImportExtensionsKt"), "processToStream")

        deprecations.map { it.replaceWith.expression } shouldBe List(4) { "this.processToLazyStream()" }
        deprecations.forEach {
            it.replaceWith.imports.toList() shouldBe listOf("ch.difty.kris.processToLazyStream")
            it.message shouldContain "0.7.0"
        }
    }

    /** The [Deprecated] annotations of the methods with the given name, one per declared Kotlin function. */
    private fun deprecationsOf(type: Class<*>, methodName: String): List<Deprecated> =
        type.declaredMethods
            .filter { it.name == methodName && java.lang.reflect.Modifier.isStatic(it.modifiers) }
            .filter { method -> method.parameterTypes.any { it == DispatcherProvider::class.java } }
            .map { method -> method.getAnnotation(Deprecated::class.java) ?: error("$method is not deprecated") }
}
