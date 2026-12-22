package com.olivebridge.allends.gate

import com.olivebridge.allends.core.domain.AppVersion
import com.olivebridge.allends.core.domain.Notice
import com.olivebridge.allends.core.domain.UpdatePolicy
import com.olivebridge.allends.core.domain.UpdateRequirement

/** 앱 위에 띄울 업데이트 안내나 공지. */
sealed interface AppGate {
    /** 앱을 쓰지 못하게 막는지. 막는 동안에는 알림 권한을 묻지 않는다. */
    val blocksApp: Boolean get() = false

    data object None : AppGate

    /** 최소 버전보다 낮다. 닫을 수 없다. */
    data class RequiredUpdate(val storeUrl: String) : AppGate {
        override val blocksApp get() = true
    }

    /** 최신 버전보다 낮다. 닫으면 그 최신 버전으로는 다시 띄우지 않는다. */
    data class RecommendedUpdate(val latest: AppVersion, val storeUrl: String) : AppGate

    /** 공지. 닫을 수 없으면 기간이 끝날 때까지 앱을 막고, 닫으면 다음 공지를 본다. */
    data class Announcement(val notice: Notice) : AppGate {
        override val blocksApp get() = !notice.isDismissible
    }

    companion object {
        /**
         * 강제 업데이트, 막는 공지, 권장 업데이트, 닫을 수 있는 공지 순으로 하나를 고른다.
         *
         * [notices] 는 지금 보일 공지만 서버 순서대로 넘긴다. [installed] 를 해석하지 못했으면(null) 업데이트를 요구하지 않는다.
         */
        fun resolve(
            update: UpdatePolicy?,
            notices: List<Notice>,
            installed: AppVersion?,
            dismissedUpdate: AppVersion?,
        ): AppGate {
            val requirement = installed?.let { update?.requirementFor(it) }
            if (update != null && requirement == UpdateRequirement.REQUIRED) return RequiredUpdate(update.storeUrl)
            notices.find { !it.isDismissible }?.let { return Announcement(it) }
            if (update != null && requirement == UpdateRequirement.RECOMMENDED) {
                val isNew = dismissedUpdate == null || dismissedUpdate < update.latestVersion
                if (isNew) return RecommendedUpdate(update.latestVersion, update.storeUrl)
            }
            return notices.firstOrNull()?.let(::Announcement) ?: None
        }
    }
}
