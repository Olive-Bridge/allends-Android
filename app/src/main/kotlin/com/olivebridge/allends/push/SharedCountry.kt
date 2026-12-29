package com.olivebridge.allends.push

import android.content.Intent
import com.olivebridge.allends.core.navigation.linkedCountryOrNull

/** 공유한 나라 주소를 눌러 열렸으면 그 나라의 ISO2. 다른 앱도 이 인텐트를 만들 수 있어 주소를 다시 검사한다. */
internal fun Intent.sharedCountry(): String? =
    if (action == Intent.ACTION_VIEW) dataString?.let(::linkedCountryOrNull) else null
