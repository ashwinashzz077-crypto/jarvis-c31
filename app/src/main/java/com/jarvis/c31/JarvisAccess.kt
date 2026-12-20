package com.jarvis.c31
import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
class JarvisAccess : AccessibilityService() {
 companion object { var instance: JarvisAccess? = null }
 override fun onServiceConnected() { instance = this }
 override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
 override fun onInterrupt() {}
}
