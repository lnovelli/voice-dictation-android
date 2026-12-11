package com.ludo.voicedictation.asr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GenAiPromptPolisherTest {
    @Test
    fun normalizesDetectedLanguageTagsAndRejectsUndetermined() {
        assertEquals("it", GenAiPromptPolisher.normalizeLanguageCode("it"))
        assertEquals("en-US", GenAiPromptPolisher.normalizeLanguageCode("en-US"))
        assertNull(GenAiPromptPolisher.normalizeLanguageCode("und"))
    }

    @Test
    fun requestWindowsStayBoundedAndPreserveAllText() {
        val source = ("Here is a sentence with punctuation. " + "😀 ".repeat(100))
        val windows = GenAiPromptPolisher.requestWindows(source, maxCodePoints = 128)

        assertTrue(windows.size > 1)
        assertEquals(source, windows.joinToString(""))
        assertTrue(windows.all { it.codePointCount(0, it.length) <= 128 })
        assertFalse(windows.any { it.lastOrNull()?.isHighSurrogate() == true })
    }
}
