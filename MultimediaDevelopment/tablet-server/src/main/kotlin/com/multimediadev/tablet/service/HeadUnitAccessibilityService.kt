package com.multimediadev.tablet.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.multimediadev.shared.DetectedUiNode

/**
 * Service d'accessibilité non-root (compatible Android 9 ac8257_demo et téléphones de test).
 */
class HeadUnitAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: HeadUnitAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun readCurrentScreenNodes(): List<DetectedUiNode> {
        val root = rootInActiveWindow ?: return emptyList()
        val result = mutableListOf<DetectedUiNode>()
        collectNodes(root, result)
        return result
    }

    private fun collectNodes(node: AccessibilityNodeInfo?, out: MutableList<DetectedUiNode>) {
        if (node == null) return
        val rect = Rect()
        node.getBoundsInScreen(rect)
        val text = node.text?.toString().orEmpty()
        val resId = node.viewIdResourceName.orEmpty()
        if (text.isNotBlank() || resId.isNotBlank() || node.isClickable) {
            out.add(
                DetectedUiNode(
                    className = node.className?.toString().orEmpty(),
                    text = text,
                    resourceId = resId,
                    bounds = "[${rect.left},${rect.top}][${rect.right},${rect.bottom}]",
                    clickable = node.isClickable
                )
            )
        }
        for (i in 0 until node.childCount) {
            collectNodes(node.getChild(i), out)
        }
    }

    fun clickNodeByIdOrText(resourceId: String?, text: String?): Boolean {
        val root = rootInActiveWindow ?: return false
        if (!resourceId.isNullOrBlank()) {
            val matches = root.findAccessibilityNodeInfosByViewId(resourceId)
            val target = matches.firstOrNull { it.isClickable } ?: matches.firstOrNull()
            if (target != null && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
        }
        if (!text.isNullOrBlank()) {
            val matches = root.findAccessibilityNodeInfosByText(text)
            val target = matches.firstOrNull { it.isClickable } ?: matches.firstOrNull()
            if (target != null && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
        }
        return false
    }

    fun tapAtCoordinates(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 80))
            .build()
        return dispatchGesture(gesture, null, null)
    }
}
