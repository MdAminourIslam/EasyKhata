package com.example.store_hisab_counter.ui

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
fun getTimeAgo(time: Long, currentLanguage: AppLanguage): String {
    val appText = LocalAppText.current
    val now = System.currentTimeMillis()
    val diff = now - time

    return remember(time, appText, currentLanguage) {
        if (diff < DateUtils.MINUTE_IN_MILLIS) {
            appText.justNow
        } else {
            if (currentLanguage == AppLanguage.ENG) {
                DateUtils.getRelativeTimeSpanString(time, now, DateUtils.MINUTE_IN_MILLIS).toString()
            } else {
                val seconds = diff / 1000
                val minutes = seconds / 60
                val hours = minutes / 60
                val days = hours / 24
                val months = days / 30
                val years = days / 365

                val result = when {
                    minutes < 60 -> "${minutes.toInt()} মিনিট আগে"
                    hours < 24 -> "${hours.toInt()} ঘণ্টা আগে"
                    days < 30 -> "${days.toInt()} দিন আগে"
                    months < 12 -> "${months.toInt()} মাস আগে"
                    else -> "${years.toInt()} বছর আগে"
                }
                
                result.replace('0', '০')
                    .replace('1', '১')
                    .replace('2', '২')
                    .replace('3', '৩')
                    .replace('4', '৪')
                    .replace('5', '৫')
                    .replace('6', '৬')
                    .replace('7', '৭')
                    .replace('8', '৮')
                    .replace('9', '৯')
            }
        }
    }
}
