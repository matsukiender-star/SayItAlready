package com.matsukiender.diloya

import com.matsukiender.diloya.update.AppRelease
import com.matsukiender.diloya.update.Releases
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleasesTest {
    private fun asset(name: String, digest: String? = null) = JSONObject()
        .put("name", name)
        .put("size", 100)
        .put("browser_download_url", "https://github.com/x/releases/download/$name")
        .apply { if (digest != null) put("digest", digest) }

    private fun release(tag: String, pre: Boolean, vararg assets: JSONObject, draft: Boolean = false) = JSONObject()
        .put("tag_name", tag).put("prerelease", pre).put("draft", draft).put("body", "Notas de $tag")
        .put("assets", org.json.JSONArray(assets.toList()))

    private val hashA = "a".repeat(64)

    private val api = org.json.JSONArray(
        listOf(
            release("v3.1.0-rc1", true, asset("DiloYa-v3.1.0-rc1.apk", "sha256:$hashA")),
            release("v3.0.1", false, asset("DiloYa-v3.0.1.apk"), asset("DiloYa-v3.0.1.apk.sha256")),
            release("v3.0.0", false, asset("DiloYa-v3.0.0.apk", "sha256:$hashA")),
            release("v3.0.0-rc3", true, asset("DiloYa-v3.0.0-rc3.apk", "sha256:$hashA")),
            release("v3.2.0", false, asset("DiloYa-v3.2.0.apk"), draft = true),
            release("v2.9.9", false, asset("notas.txt")),
        ),
    ).toString()

    @Test
    fun versionOrder() {
        assertTrue(Releases.compare("3.0.0-rc2", "3.0.0-rc10") < 0)
        assertTrue(Releases.compare("3.0.0-rc10", "3.0.0") < 0)
        assertTrue(Releases.compare("3.0.0", "3.0.1") < 0)
        assertTrue(Releases.compare("v3.1.0", "3.0.9") > 0)
        assertEquals(0, Releases.compare("3.0.0-rc3-debug", "v3.0.0-rc3"))
        assertEquals(0, Releases.compare("3.0", "3.0.0"))
    }

    @Test
    fun parseSkipsDraftsAndReleasesWithoutApk() {
        val list = Releases.parse(api)
        assertEquals(listOf("3.1.0-rc1", "3.0.1", "3.0.0", "3.0.0-rc3"), list.map { it.version })
        assertEquals(hashA, list[0].sha256)
        assertNull(list[1].sha256)
        assertEquals("https://github.com/x/releases/download/DiloYa-v3.0.1.apk.sha256", list[1].sha256Url)
    }

    @Test
    fun stableChannelIgnoresPrereleases() {
        val list = Releases.parse(api)
        assertEquals("3.0.1", Releases.pickUpdate(list, "3.0.0-rc3-debug", includePrereleases = false)?.version)
        assertNull(Releases.pickUpdate(list, "3.0.1", includePrereleases = false))
    }

    @Test
    fun testChannelOffersPrereleases() {
        val list = Releases.parse(api)
        assertEquals("3.1.0-rc1", Releases.pickUpdate(list, "3.0.1", includePrereleases = true)?.version)
        assertNull(Releases.pickUpdate(list, "3.1.0-rc1", includePrereleases = true))
    }

    @Test
    fun sumFileAndCacheRoundTrip() {
        assertEquals(hashA, Releases.parseSumFile("$hashA  DiloYa-v3.0.1.apk\n"))
        assertNull(Releases.parseSumFile("no es una huella"))
        val rel = Releases.parse(api)[1]
        assertEquals(rel, AppRelease.fromJson(JSONObject(rel.toJson().toString())))
    }
}
