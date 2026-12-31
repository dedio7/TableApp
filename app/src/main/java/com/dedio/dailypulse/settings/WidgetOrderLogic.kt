package com.dedio.dailypulse.settings

/**
 * Pure draft operations for dashboard reorder mode: order and enabled states are
 * edited together and committed only on Fatto. Disabled widgets stay in the same
 * list so they remain draggable and keep their slot when toggled.
 */
object WidgetOrderLogic {
    fun merge(savedOrder: List<String>, availableIds: List<String>): List<String> {
        val known = availableIds.toSet()
        return (savedOrder.filter { it in known } + availableIds).distinct()
    }

    /** Index in the full order where [draggedId] lands when dropped on [targetId]. */
    fun targetIndex(order: List<String>, draggedId: String, targetId: String): Int? {
        if (draggedId !in order || targetId == draggedId) return null
        return order.indexOf(targetId).takeIf { it >= 0 }
    }

    fun moveToTarget(order: List<String>, draggedId: String, targetId: String): List<String> {
        val target = targetIndex(order, draggedId, targetId) ?: return order
        return move(order, draggedId, target)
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

/** Session draft holding both the widget order and the enabled/disabled states. */
data class WidgetReorderDraft(
    val order: List<String>,
    val enabledIds: Set<String>,
) {
    val allDisabled: Boolean get() = enabledIds.isEmpty()

    fun toggle(widgetId: String): WidgetReorderDraft = copy(
        enabledIds = if (widgetId in enabledIds) enabledIds - widgetId else enabledIds + widgetId,
    )

    fun move(widgetId: String, targetIndex: Int): WidgetReorderDraft = copy(
        order = WidgetOrderLogic.move(order, widgetId, targetIndex),
    )

    fun moveToTarget(widgetId: String, targetId: String): WidgetReorderDraft = copy(
        order = WidgetOrderLogic.moveToTarget(order, widgetId, targetId),
    )

    /** Drops unknown IDs (from older installs) and appends newly introduced widgets once. */
    fun mergedWith(availableIds: List<String>): WidgetReorderDraft {
        val known = availableIds.toSet()
        return copy(
            order = WidgetOrderLogic.merge(order, availableIds),
            enabledIds = enabledIds.filter { it in known }.toSet(),
        )
    }
}
