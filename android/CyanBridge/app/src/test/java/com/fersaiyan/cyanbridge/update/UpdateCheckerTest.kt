// SPDX-License-Identifier: Apache-2.0
package com.fersaiyan.cyanbridge.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateCheckerTest {
    @Test
    fun versionCodeComesAfterThePlus() {
        assertEquals(1, UpdateChecker.versionCodeFromTag("v0.1.0+1"))
        assertEquals(12, UpdateChecker.versionCodeFromTag("v0.3.2+12"))
        assertEquals(5, UpdateChecker.versionCodeFromTag("v0.1.0+5-rc1"))
        assertNull(UpdateChecker.versionCodeFromTag("v0.1.0"))
        assertNull(UpdateChecker.versionCodeFromTag("v0.1.0+abc"))
    }

    @Test
    fun versionNameIsBeforeThePlus() {
        assertEquals("0.1.0", UpdateChecker.versionNameFromTag("v0.1.0+1"))
    }

    @Test
    fun sha256IsReadForTheExactFileName() {
        val hash = "a".repeat(64)
        val other = "b".repeat(64)
        val sums = "$other  joaninha-0.1.0+1-arm64-v8a.apk.old\n$hash  joaninha-0.1.0+1-arm64-v8a.apk\n"
        assertEquals(hash, UpdateChecker.sha256For(sums, "joaninha-0.1.0+1-arm64-v8a.apk"))
        assertEquals(hash, UpdateChecker.sha256For("$hash *x.apk", "x.apk"))
        assertNull(UpdateChecker.sha256For(sums, "missing.apk"))
        assertNull(UpdateChecker.sha256For("not-a-hash  x.apk", "x.apk"))
    }
}
