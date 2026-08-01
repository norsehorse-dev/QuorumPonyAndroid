// SPDX-License-Identifier: Apache-2.0
package app.quorumpony

import android.app.Application
import android.content.Context
import android.content.SharedPreferences

class QuorumPonyApp : Application()

/** Small typed wrapper over SharedPreferences (mirrors iOS @AppStorage keys). */
object Prefs {
    private const val FILE = "quorumpony"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun hasOnboarded(context: Context): Boolean =
        prefs(context).getBoolean("hasOnboarded", false)

    fun setHasOnboarded(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean("hasOnboarded", value).apply()

    fun requireBiometric(context: Context): Boolean =
        prefs(context).getBoolean("requireBiometric", true)

    fun setRequireBiometric(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean("requireBiometric", value).apply()
}
