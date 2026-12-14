package com.ludo.voicedictation.asr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TranscriptPolisherTest {
    private val polisher = TranscriptPolisher()

    @Test fun stripsThroughClosingTagEvenWithoutOpeningTag() {
        assertEquals("Final transcript", TranscriptPolisher.stripThinkingPrefix("reasoning text</think>\nFinal transcript"))
    }

    @Test fun leavesResponsesWithoutClosingTagUnchanged() {
        assertEquals("Ordinary polished text", TranscriptPolisher.stripThinkingPrefix("Ordinary polished text"))
    }

    @Test fun ignoresClosingTagCaseAndReturnsEmptyForThinkOnlyResponse() {
        assertEquals("Answer", TranscriptPolisher.stripThinkingPrefix("reasoning</THINK> Answer"))
        assertEquals("", TranscriptPolisher.stripThinkingPrefix("reasoning</think>"))
    }

    @Test fun acceptsPlainTextAsThePolishedTranscript() {
        assertEquals(
            "Cleaned transcript.",
            polisher.parsePolishedTranscript("Cleaned transcript.", "Cleaned transcript.")
        )
        assertEquals(
            "Cleaned transcript.",
            polisher.parsePolishedTranscript("reasoning</think> Cleaned transcript.", "Cleaned transcript.")
        )
    }

    @Test fun rendersRawTranscriptPlaceholderAndAppendsTranscriptForLegacyPrompts() {
        assertEquals(
            "Before <transcript>hello</transcript> after",
            TranscriptPolisher.renderPromptTemplate(
                "Before <transcript>${TranscriptPolisher.RAW_TRANSCRIPT_PLACEHOLDER}</transcript> after",
                "hello"
            )
        )
        assertEquals(
            "Legacy prompt\n\n## Task\n<transcript>hello</transcript>\nCleaned:",
            TranscriptPolisher.renderPromptTemplate("Legacy prompt", "hello")
        )
        assertEquals(
            "<transcript>abc</transcript>",
            TranscriptPolisher.renderPromptTemplate(
                "<transcript>${TranscriptPolisher.RAW_TRANSCRIPT_PLACEHOLDER}</transcript>",
                "a<b>c"
            )
        )
    }

    @Test fun polishedLengthMustStayWithinRequestedRatiosUsingCodePoints() {
        assertTrue(TranscriptPolisher.hasSanePolishedLength("1234567890", "1234567"))
        assertTrue(TranscriptPolisher.hasSanePolishedLength("1234567890", "123456789012"))
        assertTrue(TranscriptPolisher.hasSanePolishedLength("1234567890", "12345"))
        assertTrue(TranscriptPolisher.hasSanePolishedLength("1234567890", "1234"))
        assertTrue(TranscriptPolisher.hasSanePolishedLength("1234567890", "123"))
        assertFalse(TranscriptPolisher.hasSanePolishedLength("1234567890", "12"))
        assertFalse(TranscriptPolisher.hasSanePolishedLength("1234567890", "1234567890123"))
        assertTrue(TranscriptPolisher.hasSanePolishedLength("😀".repeat(10), "x".repeat(7)))
        assertTrue(TranscriptPolisher.hasSanePolishedLength("😀".repeat(20), "x".repeat(9)))
        assertTrue(TranscriptPolisher.hasSanePolishedLength("😀".repeat(20), "x".repeat(6)))
        assertFalse(TranscriptPolisher.hasSanePolishedLength("😀".repeat(20), "x".repeat(5)))
        assertTrue(TranscriptPolisher.hasSanePolishedLength("😀".repeat(20), "x".repeat(25)))
        assertFalse(TranscriptPolisher.hasSanePolishedLength("😀".repeat(20), "x".repeat(26)))
        assertFalse(TranscriptPolisher.hasSanePolishedLength("1234567890", ""))
    }

    @Test fun httpLengthFailuresAreMarkedForUserFeedback() {
        assertEquals("123", polisher.parsePolishedTranscript("123", "1234567890"))
        for (result in listOf("12", "1234567890123", "")) {
            val error = assertThrows(TranscriptPolisher.PolisherException::class.java) {
                polisher.parsePolishedTranscript(result, "1234567890")
            }
            assertTrue(error.lengthRejected)
        }
    }
}
