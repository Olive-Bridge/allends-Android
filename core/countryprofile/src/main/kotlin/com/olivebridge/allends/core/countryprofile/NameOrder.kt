package com.olivebridge.allends.core.countryprofile

import android.icu.text.AlphabeticIndex
import android.icu.text.Collator
import com.olivebridge.allends.core.domain.AppLanguage
import java.text.Normalizer
import java.util.Locale

/** 색인에 넣을 수 없는 이름(빈 문자열, 숫자 등)의 키. */
const val FALLBACK_KEY = "#"

private val KoreanKeys = "ㄱㄴㄷㄹㅁㅂㅅㅇㅈㅊㅋㅌㅍㅎ".map(Char::toString)
private val LatinKeys = ('A'..'Z').map(Char::toString)

/** 병음은 I·U·V 로 시작하지 않는다. */
private val ChineseKeys = LatinKeys - setOf("I", "U", "V")

private val AppLanguage.isChinese get() = locale.language == Locale.CHINESE.language

/** 화면 오른쪽에 보이는 색인. */
val AppLanguage.indexKeys: List<String>
    get() = when {
        this == AppLanguage.KOREAN -> KoreanKeys
        isChinese -> ChineseKeys
        else -> LatinKeys
    }

/** 한 언어의 정렬 순서와 색인 키. 만드는 값이 커서 목록 하나에 한 번만 만든다. */
class NameOrder(private val language: AppLanguage) {
    // 번체의 기본 순서는 획순이라, 병음 색인과 맞게 중국어는 모두 병음순으로 정렬한다.
    private val collationLocale = if (language.isChinese) PinyinLocale else language.locale
    private val pinyin = if (language.isChinese) AlphabeticIndex<Unit>(PinyinLocale).buildImmutableIndex() else null

    val comparator: Comparator<String> = Collator.getInstance(collationLocale).let { collator ->
        Comparator { a, b -> collator.compare(reading(a), reading(b)) }
    }

    fun key(name: String): String {
        val first = name.firstOrNull() ?: return FALLBACK_KEY
        return when {
            first in HangulSyllables -> InitialConsonants[(first - HangulSyllables.first) / SYLLABLES_PER_INITIAL]
            pinyin != null -> pinyin.getBucket(pinyin.getBucketIndex(reading(name))).label.takeIf { it in ChineseKeys }
            else -> first.toString().withoutMarks().uppercase(Locale.ROOT).take(1).takeIf { it.single().isLetter() }
        } ?: FALLBACK_KEY
    }

    /** 秘鲁(페루)의 秘 는 bì 로 읽는데 정렬 데이터에는 mì 로 있다. 같은 소리인 必 로 바꿔 자리를 맞춘다. */
    private fun reading(name: String) = if (language.isChinese && name.startsWith('秘')) "必" + name.drop(1) else name
}

/** 앞뒤 공백, 대소문자, 악센트를 가리지 않게 만든 글자. 공백만 있으면 빈 문자열이다. */
fun searchable(text: String): String = text.trim().withoutMarks().lowercase(Locale.ROOT)

/** 악센트를 지운 글자. 한글 음절은 그대로다. */
private fun String.withoutMarks(): String =
    Normalizer.normalize(Normalizer.normalize(this, Normalizer.Form.NFD).replace(Marks, ""), Normalizer.Form.NFC)

private val Marks = Regex("\\p{Mn}")
private val PinyinLocale: Locale = Locale.forLanguageTag("zh-u-co-pinyin")
private val HangulSyllables = '가'..'힣'

/** 중성 21 × 종성 28. */
private const val SYLLABLES_PER_INITIAL = 588

/** 초성 19개. 쌍자음은 기본 자음에 합친다. */
private val InitialConsonants = "ㄱㄱㄴㄷㄷㄹㅁㅂㅂㅅㅅㅇㅈㅈㅊㅋㅌㅍㅎ".map(Char::toString)
