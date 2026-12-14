package ts.fortitalk.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ts.fortitalk.engine.link.TeamSpeakLinkParser

class TeamSpeakLinkParserTest {
    @Test
    fun plainHost() {
        val p = TeamSpeakLinkParser.parse("demo.example.com")
        assertEquals("demo.example.com", p?.host)
        assertEquals(9987, p?.port)
    }

    @Test
    fun hostWithPort() {
        val p = TeamSpeakLinkParser.parse("demo.example.com:9988")
        assertEquals("demo.example.com", p?.host)
        assertEquals(9988, p?.port)
    }

    @Test
    fun ts3serverLinkWithPassword() {
        val p = TeamSpeakLinkParser.parse("ts3server://ts.example.com:9987?password=secret&nickname=Bob")
        assertEquals("ts.example.com", p?.host)
        assertEquals(9987, p?.port)
        assertEquals("secret", p?.password)
        assertEquals("Bob", p?.nickname)
    }

    @Test
    fun teamspeakLink() {
        val p = TeamSpeakLinkParser.parse("teamspeak://voice.example.org")
        assertEquals("voice.example.org", p?.host)
        assertEquals(9987, p?.port)
    }

    @Test
    fun ipv6Link() {
        val p = TeamSpeakLinkParser.parse("ts3server://[2001:db8::1]:9987")
        assertEquals("[2001:db8::1]", p?.host)
        assertEquals(9987, p?.port)
    }

    @Test
    fun badPortReturnsNull() {
        assertNull(TeamSpeakLinkParser.parse("demo.example.com:99999"))
    }

    @Test
    fun blankReturnsNull() {
        assertNull(TeamSpeakLinkParser.parse(""))
        assertNull(TeamSpeakLinkParser.parse("   "))
    }

    @Test
    fun httpLinkReturnsNull() {
        assertNull(TeamSpeakLinkParser.parse("https://example.com"))
    }
}
