package com.jhaiian.lucky.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.jhaiian.lucky.R

enum class LauncherIcon(
    val alias: String,
    @StringRes val label: Int,
    @ColorRes val background: Int,
    @DrawableRes val foreground: Int
) {
    CLASSIC("com.jhaiian.lucky.LauncherClassic", R.string.launcher_icon_classic, R.color.ic_launcher_bg, R.drawable.ic_launcher_foreground),
    DAYLIGHT("com.jhaiian.lucky.LauncherDaylight", R.string.launcher_icon_daylight, R.color.ic_launcher_bg_daylight, R.drawable.ic_launcher_foreground_purple),
    VIOLET("com.jhaiian.lucky.LauncherViolet", R.string.launcher_icon_violet, R.color.ic_launcher_bg_violet, R.drawable.ic_launcher_foreground),
    OCEAN("com.jhaiian.lucky.LauncherOcean", R.string.launcher_icon_ocean, R.color.ic_launcher_bg_ocean, R.drawable.ic_launcher_foreground_white),
    FOREST("com.jhaiian.lucky.LauncherForest", R.string.launcher_icon_forest, R.color.ic_launcher_bg_forest, R.drawable.ic_launcher_foreground_white),
    SUNSET("com.jhaiian.lucky.LauncherSunset", R.string.launcher_icon_sunset, R.color.ic_launcher_bg_sunset, R.drawable.ic_launcher_foreground_white),
    ROSE("com.jhaiian.lucky.LauncherRose", R.string.launcher_icon_rose, R.color.ic_launcher_bg_rose, R.drawable.ic_launcher_foreground_white),
    MIDNIGHT("com.jhaiian.lucky.LauncherMidnight", R.string.launcher_icon_midnight, R.color.ic_launcher_bg_midnight, R.drawable.ic_launcher_foreground_blue),
    NOIR("com.jhaiian.lucky.LauncherNoir", R.string.launcher_icon_noir, R.color.ic_launcher_bg_noir, R.drawable.ic_launcher_foreground_white),
    CHRISTMAS("com.jhaiian.lucky.LauncherChristmas", R.string.launcher_icon_christmas, R.color.ic_launcher_bg_christmas, R.drawable.ic_launcher_foreground_christmas),
    DOOMSDAY("com.jhaiian.lucky.LauncherDoomsday", R.string.launcher_icon_doomsday, R.color.ic_launcher_bg_doomsday, R.drawable.ic_launcher_foreground_doomsday)
}

object LauncherIcons {
    fun current(context: Context): LauncherIcon {
        val manager = context.packageManager
        val enabled = LauncherIcon.entries.firstOrNull { icon ->
            icon != LauncherIcon.CLASSIC &&
                manager.getComponentEnabledSetting(component(context, icon)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }
        return enabled ?: LauncherIcon.CLASSIC
    }

    fun apply(context: Context, icon: LauncherIcon) {
        val manager = context.packageManager
        manager.setComponentEnabledSetting(
            component(context, icon),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        LauncherIcon.entries.filter { it != icon }.forEach { other ->
            manager.setComponentEnabledSetting(
                component(context, other),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }

    private fun component(context: Context, icon: LauncherIcon) = ComponentName(context, icon.alias)
}
