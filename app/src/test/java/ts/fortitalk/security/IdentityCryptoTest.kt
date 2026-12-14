package ts.fortitalk.security

import javax.crypto.KeyGenerator
import org.junit.Assert.assertEquals
import org.junit.Test
import ts.fortitalk.security.IdentityCrypto

class IdentityCryptoTest {
    @Test
    fun roundtrip() {
        val kg = KeyGenerator.getInstance("AES")
        kg.init(256)
        val key = kg.generateKey()
        val crypto = IdentityCrypto(key)
        val plain = "secret identity blob"
        val blob = crypto.encrypt(plain)
        assertEquals(plain, crypto.decrypt(blob))
    }
}