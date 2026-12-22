package com.olivebridge.allends.core.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async

/**
 * 같은 키의 일이 진행 중이면 새로 시작하지 않고 그 결과를 함께 기다린다. 끝난 일은 기억하지 않는다.
 *
 * 일은 [scope] 에서 돈다. 먼저 부른 화면이 사라져도 함께 기다리는 쪽의 일은 끊기지 않는다.
 */
internal class SingleFlight<K : Any, V>(private val scope: CoroutineScope) {
    private val running = mutableMapOf<K, Deferred<V>>()

    suspend fun run(key: K, block: suspend () -> V): V {
        val task = synchronized(running) {
            running.getOrPut(key) {
                scope.async(start = CoroutineStart.LAZY) {
                    try {
                        block()
                    } finally {
                        synchronized(running) { running.remove(key) }
                    }
                }
            }
        }
        // 바로 취소돼도 시작은 해 둔다. 시작하지 않으면 목록에서 지워지지 않는다.
        task.start()
        return task.await()
    }
}
