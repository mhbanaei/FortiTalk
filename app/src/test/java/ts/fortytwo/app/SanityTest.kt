package ts.fortytwo.app

import org.junit.Assert.assertEquals
import org.junit.Test

class SanityTest {
    @Test
    fun applicationIdIsCorrect() {
        assertEquals("ts.fortytwo.app.debug", BuildConfig.APPLICATION_ID)
    }
}
