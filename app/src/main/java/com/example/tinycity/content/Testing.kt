package com.example.tinycity.content

import android.util.Log
import com.example.tinycity.BuildConfig

/** True in a debug build when this test switch is on: adb shell setprop log.tag.[tag] DEBUG. */
fun testing(tag: String) = BuildConfig.DEBUG && Log.isLoggable(tag, Log.DEBUG)