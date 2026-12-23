package com.meki.voice

import android.accessibilityservice.AccessibilityService
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.content.Intent

/**
 * Screen par kaam: type, click, scroll, back/home, DND, shade, lock, screenshot.
 * Sab kuch sirf command aane par — koi background reading nahi.
 */
class MekiAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: MekiAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun global(action: Int): Boolean = try {
        performGlobalAction(action)
    } catch (e: Exception) {
        false
    }

    fun back(): Boolean = global(GLOBAL_ACTION_BACK)
    fun home(): Boolean = global(GLOBAL_ACTION_HOME)
    fun recents(): Boolean = global(GLOBAL_ACTION_RECENTS)
    fun shadeOpen(): Boolean = global(GLOBAL_ACTION_NOTIFICATIONS)
    fun shadeClose(): Boolean = global(GLOBAL_ACTION_NOTIFICATIONS)

    fun lockScreen(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) global(GLOBAL_ACTION_LOCK_SCREEN) else false

    fun screenshot(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) global(GLOBAL_ACTION_TAKE_SCREENSHOT) else false

    /** DND: notification policy access chahiye. Na ho to panel khol dete hain. */
    fun setDnd(on: Boolean): Boolean {
        return try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (!nm.isNotificationPolicyAccessGranted) return false
            nm.setInterruptionFilter(
                if (on) NotificationManager.INTERRUPTION_FILTER_NONE
                else NotificationManager.INTERRUPTION_FILTER_ALL
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    fun typeText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val target = findEditable(root, 0) ?: return false
        try {
            target.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
            val args = Bundle()
            args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
            return target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        } catch (e: Exception) {
            return false
        }
    }

    fun pressEnter(): Boolean {
        val root = rootInActiveWindow ?: return false
        val target = findEditable(root, 0) ?: return false
        return try {
            target.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
        } catch (e: Exception) {
            false
        }
    }

    fun clickText(query: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val q = Wake.normalize(query)
        val node = findByText(root, q, 0) ?: return false
        var cur: AccessibilityNodeInfo? = node
        var depth = 0
        while (cur != null && depth < 6) {
            if (cur.isClickable) {
                return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            cur = cur.parent
            depth++
        }
        return try {
            node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        } catch (e: Exception) {
            false
        }
    }

    fun scroll(forward: Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        val action = if (forward) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        return try {
            if (root.performAction(action)) true else findScrollable(root, 0)?.performAction(action) ?: false
        } catch (e: Exception) {
            false
        }
    }

    private fun findEditable(node: AccessibilityNodeInfo?, depth: Int): AccessibilityNodeInfo? {
        if (node == null || depth > 25) return null
        if (node.isEditable) return node
        for (i in 0 until node.childCount) {
            val r = findEditable(node.getChild(i), depth + 1)
            if (r != null) return r
        }
        return null
    }

    private fun findScrollable(node: AccessibilityNodeInfo?, depth: Int): AccessibilityNodeInfo? {
        if (node == null || depth > 25) return null
        if (node.isScrollable) return node
        for (i in 0 until node.childCount) {
            val r = findScrollable(node.getChild(i), depth + 1)
            if (r != null) return r
        }
        return null
    }

    private fun findByText(node: AccessibilityNodeInfo?, query: String, depth: Int): AccessibilityNodeInfo? {
        if (node == null || depth > 25 || query.isBlank()) return null
        val label = (node.text?.toString() ?: "") + " " + (node.contentDescription?.toString() ?: "")
        if (label.isNotBlank()) {
            val n = Wake.normalize(label)
            if (n.contains(query) || Wake.fuzzy(n.split(' ').firstOrNull() ?: n, query)) return node
        }
        for (i in 0 until node.childCount) {
            val r = findByText(node.getChild(i), query, depth + 1)
            if (r != null) return r
        }
        return null
    }
}
