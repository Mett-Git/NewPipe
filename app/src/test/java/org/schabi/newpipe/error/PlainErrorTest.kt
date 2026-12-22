package org.schabi.newpipe.error

import java.io.IOException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.schabi.newpipe.R
import org.schabi.newpipe.extractor.exceptions.ParsingException

class PlainErrorTest {
    @Test
    fun `finds the error and its causes, not the program lines`() {
        val error = ParsingException("a: b", IOException("x", UnknownHostException("host")))
        assertEquals(
            listOf("ParsingException" to "a: b", "IOException" to "x", "UnknownHostException" to "host"),
            PlainError.causes(error.stackTraceToString())
        )
    }

    @Test
    fun `reads nested classes`() {
        val trace = "com.google.HttpDataSource\$InvalidResponseCodeException: Response code: 403\n\tat a.b"
        assertEquals(
            listOf("InvalidResponseCodeException" to "Response code: 403"),
            PlainError.causes(trace)
        )
    }

    @Test
    fun `every known extractor error has its own words`() {
        assertEquals(R.string.vt_err_offline, PlainError.phrase("UnknownHostException"))
        assertEquals(R.string.vt_err_reading, PlainError.phrase("ParsingException"))
        assertEquals(R.string.vt_err_saved, PlainError.phrase("SQLiteConstraintException"))
        assertEquals(R.string.vt_err_internal, PlainError.phrase("NullPointerException"))
        assertNull(PlainError.phrase("RuntimeException"))
    }

    @Test
    fun `finds the link in the request`() {
        assertEquals(
            "https://www.youtube.com/watch?v=abc",
            PlainError.link("Loading failed for [Title]: https://www.youtube.com/watch?v=abc")
        )
        assertNull(PlainError.link("Loading playlists"))
    }
}
