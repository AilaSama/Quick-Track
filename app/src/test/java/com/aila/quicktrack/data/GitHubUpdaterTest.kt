package com.aila.quicktrack.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdaterTest {

    @Test
    fun parsesVersionsAndOrdersChannelsCorrectly() {
        val alpha = ReleaseVersionParser.parse("v0.6.0-alpha")!!
        val beta = ReleaseVersionParser.parse("v0.6.0-beta")!!
        val stable = ReleaseVersionParser.parse("v0.6.0-stable")!!
        val nextAlpha = ReleaseVersionParser.parse("v0.7.0-alpha")!!
        val twoSegStable = ReleaseVersionParser.parse("v1.0-stable")!!
        val threeSegStable = ReleaseVersionParser.parse("v1.0.0-stable")!!

        assertTrue(alpha < beta)
        assertTrue(beta < stable)
        assertTrue(stable < nextAlpha)
        assertEquals(twoSegStable, threeSegStable)
        assertTrue(ReleaseVersionParser.parse("0.8.1-alpha")!! < threeSegStable)
        assertEquals(UpdateChannel.STABLE, ReleaseVersionParser.parse("v1.0.0")!!.channel)
    }

    @Test
    fun formatsApkAssetNamesWithVersionAndChannel() {
        assertEquals("QuickTrack-0.6.0-alpha.apk", ReleaseVersionParser.formatApkFileName("v0.6.0-alpha"))
        assertEquals("QuickTrack-0.7.0-beta.apk", ReleaseVersionParser.formatApkFileName("v0.7.0-beta"))
        assertEquals("QuickTrack-1.0.0-stable.apk", ReleaseVersionParser.formatApkFileName("v1.0.0"))
        assertEquals("QuickTrack-1.0.0-stable.apk", ReleaseVersionParser.formatApkFileName("v1.0.0-stable"))
    }

    @Test
    fun picksBestUpdateAccordingToSelectedChannel() {
        val releasesJson = """
            [
              {
                "tag_name": "v0.8.0-alpha",
                "draft": false,
                "prerelease": true,
                "assets": [
                  {
                    "name": "QuickTrack-0.8.0-alpha.apk",
                    "browser_download_url": "https://example.com/QuickTrack-0.8.0-alpha.apk",
                    "size": 1500000
                  }
                ]
              },
              {
                "tag_name": "v0.7.0-beta",
                "draft": false,
                "prerelease": true,
                "assets": [
                  {
                    "name": "QuickTrack-0.7.0-beta.apk",
                    "browser_download_url": "https://example.com/QuickTrack-0.7.0-beta.apk",
                    "size": 1400000
                  }
                ]
              },
              {
                "tag_name": "v0.6.5-stable",
                "draft": false,
                "prerelease": false,
                "assets": [
                  {
                    "name": "QuickTrack-0.6.5-stable.apk",
                    "browser_download_url": "https://example.com/QuickTrack-0.6.5-stable.apk",
                    "size": 1350000
                  }
                ]
              }
            ]
        """.trimIndent()

        val stablePick = ReleaseVersionParser.pickBestUpdate(
            releasesJson = releasesJson,
            currentVersionName = "0.6.0-alpha",
            selectedChannel = UpdateChannel.STABLE
        )
        assertNotNull(stablePick)
        assertEquals("v0.6.5-stable", stablePick!!.tagName)

        val betaPick = ReleaseVersionParser.pickBestUpdate(
            releasesJson = releasesJson,
            currentVersionName = "0.6.0-alpha",
            selectedChannel = UpdateChannel.BETA
        )
        assertNotNull(betaPick)
        assertEquals("v0.7.0-beta", betaPick!!.tagName)

        val alphaPick = ReleaseVersionParser.pickBestUpdate(
            releasesJson = releasesJson,
            currentVersionName = "0.6.0-alpha",
            selectedChannel = UpdateChannel.ALPHA
        )
        assertNotNull(alphaPick)
        assertEquals("v0.8.0-alpha", alphaPick!!.tagName)
        assertEquals("0.8.0-alpha.apk", alphaPick.displayVersionApkName)

        val upToDate = ReleaseVersionParser.pickBestUpdate(
            releasesJson = releasesJson,
            currentVersionName = "0.8.0-alpha",
            selectedChannel = UpdateChannel.ALPHA
        )
        assertNull(upToDate)
    }

    @Test
    fun parsesAtomFeedFallbackAcrossChannels() {
        val atomXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <entry>
                <link rel="alternate" type="text/html" href="https://github.com/AilaSama/Quick-Track/releases/tag/v0.9.0-alpha"/>
              </entry>
              <entry>
                <link rel="alternate" type="text/html" href="https://github.com/AilaSama/Quick-Track/releases/tag/v0.8.5-beta"/>
              </entry>
              <entry>
                <link rel="alternate" type="text/html" href="https://github.com/AilaSama/Quick-Track/releases/tag/v0.8.2-stable"/>
              </entry>
            </feed>
        """.trimIndent()

        val alphaPick = ReleaseVersionParser.pickBestUpdateFromAtom(
            atomXml = atomXml,
            repoOwner = "AilaSama",
            repoName = "Quick-Track",
            currentVersionName = "0.8.1-alpha",
            selectedChannel = UpdateChannel.ALPHA
        )
        assertNotNull(alphaPick)
        assertEquals("v0.9.0-alpha", alphaPick!!.tagName)
        assertEquals("QuickTrack-0.9.0-alpha.apk", alphaPick.assetName)
        assertEquals("0.9.0-alpha.apk", alphaPick.displayVersionApkName)
        assertEquals(
            "https://github.com/AilaSama/Quick-Track/releases/download/v0.9.0-alpha/QuickTrack-0.9.0-alpha.apk",
            alphaPick.downloadUrl
        )

        val betaPick = ReleaseVersionParser.pickBestUpdateFromAtom(
            atomXml = atomXml,
            repoOwner = "AilaSama",
            repoName = "Quick-Track",
            currentVersionName = "0.8.1-alpha",
            selectedChannel = UpdateChannel.BETA
        )
        assertEquals("v0.8.5-beta", betaPick!!.tagName)

        val stablePick = ReleaseVersionParser.pickBestUpdateFromAtom(
            atomXml = atomXml,
            repoOwner = "AilaSama",
            repoName = "Quick-Track",
            currentVersionName = "0.8.1-alpha",
            selectedChannel = UpdateChannel.STABLE
        )
        assertEquals("v0.8.2-stable", stablePick!!.tagName)
    }
}
