package com.scamshield.app



import android.content.Context

object Prefs {
    fun sp(c: Context) = c.getSharedPreferences("scamshield", Context.MODE_PRIVATE)
}