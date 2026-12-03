package io.github.trysac.dpia_privacy_by_design

import net.jqwik.api.ForAll
import net.jqwik.api.Property
import org.junit.jupiter.api.Assertions.assertTrue

/** Property tests of the parser. */
class ParserPropertiesTest {
    @Property
    fun parserOnlyThrowsTypedErrors(
        @ForAll text: String,
    ) {
        try {
            parseProcessing(text)
        } catch (e: DpiaException) {
            assertTrue(e.code.isNotEmpty())
        }
    }
}
