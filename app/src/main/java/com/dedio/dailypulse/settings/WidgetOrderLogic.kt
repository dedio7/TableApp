package com.dedio.dailypulse.settings

/**
 * Pure ordering operations for the dedicated dashboard reorder screen.
 * Disabled widgets stay in the same list and can be moved like enabled widgets.
 */
object WidgetOrderLogic {
    fun merge(savedOrder: List<String>, availableIds: List<String>): List<String> {
        val known = availableIds.toSet()
        return (savedOrder.filter { it in known } + availableIds).distinct()
    }

    fun move(order: List<String>, widgetId: String, targetIndex: Int): List<String> {
        val fromIndex = order.indexOf(widgetId)
        if (fromIndex < 0 || order.isEmpty()) return order
        val safeTarget = targetIndex.coerceIn(0, order.lastIndex)
        if (fromIndex == safeTarget) return order
        return order.toMutableList().apply {
            add(safeTarget, removeAt(fromIndex))
        }
    }

    fun cancel(originalOrder: List<String>): List<String> = originalOrder.toList()
}
