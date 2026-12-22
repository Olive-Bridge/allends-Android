package com.olivebridge.allends.feature.world

/** 색인의 한 칸. */
internal sealed interface IndexBarItem {
    /** 누르면 갈 키. */
    val key: String

    data class Key(override val key: String) : IndexBarItem

    /** 접힌 키들의 자리에 놓는 점. 가운데 키로 간다. */
    data class Fold(override val key: String) : IndexBarItem
}

/**
 * [capacity] 칸 안에 들어가게 색인을 만든다.
 *
 * 1. 다 들어가면 그대로 둔다(나라가 없는 키는 흐리게 보인다).
 * 2. 아니면 나라가 없는 키를 뺀다.
 * 3. 그래도 넘치면 처음과 마지막을 남기고, 고르게 띄운 키 사이에 점을 하나씩 둔다. 칸이 모자라도 세 칸은 남긴다.
 */
internal fun indexBarItems(keys: List<String>, available: Set<String>, capacity: Int): List<IndexBarItem> {
    if (keys.size <= capacity) return keys.map(IndexBarItem::Key)
    val candidates = keys.filter { it in available }
    if (candidates.size <= maxOf(capacity, MIN_SLOTS)) return candidates.map(IndexBarItem::Key)
    // 키·점·키·…·키 로 홀수 칸을 쓴다.
    val slots = maxOf(MIN_SLOTS, if (capacity % 2 == 0) capacity - 1 else capacity)
    val gaps = slots / 2
    val positions = (0..gaps).map { (it * candidates.lastIndex + gaps / 2) / gaps }
    return buildList {
        positions.forEachIndexed { index, position ->
            val hidden = if (index == 0) IntRange.EMPTY else positions[index - 1] + 1 until position
            if (!hidden.isEmpty()) add(IndexBarItem.Fold(candidates[(hidden.first + hidden.last) / 2]))
            add(IndexBarItem.Key(candidates[position]))
        }
    }
}

private const val MIN_SLOTS = 3
