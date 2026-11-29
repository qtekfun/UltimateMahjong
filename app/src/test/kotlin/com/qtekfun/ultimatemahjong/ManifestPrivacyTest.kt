// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val EMOJI_INITIALIZER = "androidx.emoji2.text.EmojiCompatInitializer"
private const val LIFECYCLE_INITIALIZER = "androidx.lifecycle.ProcessLifecycleInitializer"

/** What the merged manifest, libraries included, lets the app do. */
// covers R-AA-2 R-AA-6
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ManifestPrivacyTest {
    private val context = RuntimeEnvironment.getApplication()
    private val packages: PackageManager = context.packageManager

    @Test
    fun theOnlyPermissionIsTheOneThatGuardsTheAppsOwnReceivers() {
        val info = packages.getPackageInfo(
            context.packageName,
            PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
        )

        assertEquals(
            listOf("${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"),
            info.requestedPermissions.orEmpty().toList()
        )
    }

    @Test
    fun noFontIsAskedOfAnotherAppAtStartup() {
        val flags = PackageManager.GET_PROVIDERS or PackageManager.GET_META_DATA
        val info = packages.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        val startup = info.providers.orEmpty().single { it.name == "androidx.startup.InitializationProvider" }

        // The other initializers are there, so the list was really read.
        assertTrue(startup.metaData.containsKey(LIFECYCLE_INITIALIZER))
        assertFalse(startup.metaData.containsKey(EMOJI_INITIALIZER))
    }
}
