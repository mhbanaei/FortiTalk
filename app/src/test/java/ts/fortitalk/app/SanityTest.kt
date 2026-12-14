package ts.fortitalk.app

import org.junit.Assert.assertEquals
import org.junit.Test

class SanityTest {
    @Test
    fun applicationIdIsCorrect() {
        assertEquals("ts.fortitalk.app.debug", BuildConfig.APPLICATION_ID)
    }
}
