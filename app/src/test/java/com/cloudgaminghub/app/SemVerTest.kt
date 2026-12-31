package com.cloudgaminghub.app.core.data.updater

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SemVerTest {

    @Test
    fun detectsNewerVersionsCorrectly() {
        assertTrue(SemVer.isNewer("v1.0.1", "1.0.0"))
        assertTrue(SemVer.isNewer("v1.2.0", "1.1.9"))
        assertTrue(SemVer.isNewer("2.0.0", "v1.99.99"))
        assertTrue(SemVer.isNewer("v1.1.0", "1.1.0-beta.1"))
        assertTrue(SemVer.isNewer("1.1.0-beta.2", "1.1.0-beta.1"))
    }

    @Test
    fun rejectsEqualOlderOrInvalidVersions() {
        assertFalse(SemVer.isNewer("v1.0.0", "1.0.0"))
        assertFalse(SemVer.isNewer("v0.9.9", "1.0.0"))
        assertFalse(SemVer.isNewer("1.0.0-alpha", "1.0.0"))
        assertFalse(SemVer.isNewer("release-nightly", "1.0.0"))
    }

    @Test
    fun parsesBuildMetadataAndShortTags() {
        assertNotNull(SemVer.parse("v1.4.2+build.99"))
        assertNotNull(SemVer.parse("2.1"))
        assertNull(SemVer.parse("abc"))
    }
}
