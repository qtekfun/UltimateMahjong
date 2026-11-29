// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import android.content.pm.PackageManager
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Platform parts that would let the app reach the network, call the player back or run a countdown. */
private val FORBIDDEN_APIS = Regex(
    listOf(
        """java\.net\.""",
        """javax\.net\.""",
        """android\.net\.(ConnectivityManager|Network|http|wifi)""",
        """android\.webkit""",
        "DownloadManager",
        "NotificationManager",
        "NotificationChannel",
        "NotificationCompat",
        """android\.app\.Notification""",
        "AlarmManager",
        "JobScheduler",
        """androidx\.work\.""",
        "CountDownTimer",
        """java\.util\.Timer"""
    ).joinToString("|")
)

/** Words of the mechanics of R-AA-1, in both languages of the app. */
private val FORBIDDEN_WORDS = Regex(
    listOf(
        "streaks?", "rewards?", "coins?", "gems?", "currency", "achievements?", "badges?", "trophy", "leaderboards?",
        "ranks?", "ranking", "daily", "bonus", "countdown", "notifications?", "congratulations", "well done",
        "high score", "better than", "faster than", "keep playing", "one more", "come back",
        "rachas?", "recompensas?", "monedas?", "logros?", "insignias?", "trofeo", "clasificación", "diari[oa]s?",
        "premios?", "cuenta atrás", "notificaci\\p{L}+", "enhorabuena", "felicidades", "récord", "mejor que",
        "sigue jugando", "una más", "vuelve pronto"
    ).joinToString("|", prefix = "(?<!\\p{L})(", postfix = ")(?!\\p{L})"),
    RegexOption.IGNORE_CASE
)

/**
 * Tripwires for what the app must never do. They do not prove that a mechanic is absent, which also takes the review in
 * `docs/research/anti-addiction-audit.md`, but they make adding one of its usual parts fail the build.
 */
// covers R-AA-1 R-AA-2 R-AA-6
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AntiAddictionTest {
    /** The merged manifest, so a permission that a library brings in counts too. */
    @Test
    fun theOnlyPermissionIsThePrivateOneOfAndroidx() {
        val context = RuntimeEnvironment.getApplication()

        val requested = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty().toList()

        assertEquals(listOf("${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"), requested)
    }

    @Test
    fun noSourceUsesTheNetworkNotificationsSchedulingOrCountdowns() {
        // Tests run in the folder of the module.
        val sources = listOf("src/main/kotlin", "../engine/src/main/kotlin")
            .flatMap { File(it).walk().filter { file -> file.extension == "kt" }.toList() }
        assertTrue("no sources found", sources.size > 50)

        val found = sources.flatMap { file ->
            FORBIDDEN_APIS.findAll(file.readText()).map { "${file.name}: ${it.value}" }.toList()
        }

        assertEquals(emptyList<String>(), found)
    }

    @Test
    fun noTextOfTheAppSpeaksOfAnEngagementMechanic() {
        val files = listOf("values", "values-es")
            .flatMap { File("src/main/res/$it").listFiles().orEmpty().toList() }
            .filter { it.name.startsWith("strings") }
        assertTrue("no strings found", files.size >= 4)
        val parser = DocumentBuilderFactory.newInstance().newDocumentBuilder()

        val found = files.flatMap { file ->
            // The text content leaves out comments and the names of the strings.
            val text = parser.parse(file).documentElement.textContent
            FORBIDDEN_WORDS.findAll(text).map { "${file.parentFile?.name}/${file.name}: ${it.value}" }.toList()
        }

        assertEquals(emptyList<String>(), found)
    }
}
