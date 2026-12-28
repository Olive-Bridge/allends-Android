package com.olivebridge.allends.core.countryprofile

import android.content.res.Configuration
import android.icu.text.CompactDecimalFormat
import android.icu.text.DateTimePatternGenerator
import android.icu.text.NumberFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import com.olivebridge.allends.core.domain.AppLanguage
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAccessor
import java.util.Locale

/** 지금 앱 언어. 언어를 바꾸면 화면이 새 언어로 다시 그려진다. */
val currentAppLanguage: AppLanguage
    @Composable @ReadOnlyComposable
    get() = LocalConfiguration.current.appLanguage

val Configuration.appLanguage: AppLanguage
    get() = AppLanguage.resolve(List(locales.size()) { locales[it].toLanguageTag() })

/** 나라 이름·날짜·숫자를 쓸 때의 로케일. 기기의 지역 설정이 아니라 앱 언어를 따라, 문구와 같은 언어로 보인다. */
val AppLanguage.locale: Locale get() = Locale.forLanguageTag(tag)

/** 앱 언어의 나라 이름. 시스템이 모르는 코드면 코드를 그대로 쓴다. */
fun countryName(iso2: String, locale: Locale): String =
    Locale.Builder().setRegion(iso2).build().getDisplayCountry(locale)

/** "12월 22일" */
fun monthAndDay(date: LocalDate, locale: Locale): String = format(date, "MMMd", locale)

/** "12월 22일 화요일" */
fun dateWithWeekday(date: LocalDate, locale: Locale): String = format(date, "MMMdEEEE", locale)

/** "2026년 12월". 줄 첫머리에 쓰므로 달 이름이 소문자인 언어도 대문자로 시작한다("Décembre 2026"). */
fun yearAndMonth(month: YearMonth, locale: Locale): String =
    format(month, "yMMMM", locale).replaceFirstChar { it.titlecase(locale) }

/** "오후 9:00". 기기가 24시간제면 "21:00". */
fun formatTime(time: LocalTime, locale: Locale, is24Hour: Boolean): String =
    format(time, if (is24Hour) "Hm" else "hm", locale)

/** "2026. 12. 22." */
internal fun numericDate(date: LocalDate, locale: Locale): String = format(date, "yMd", locale)

private fun format(value: TemporalAccessor, skeleton: String, locale: Locale): String =
    DateTimeFormatter.ofPattern(DateTimePatternGenerator.getInstance(locale).getBestPattern(skeleton), locale)
        .format(value)

/** 0~100 의 비율. 1% 미만은 소수 첫째 자리까지("0.8%"), 그 이상은 끝자리 0 을 지운다("96%", "29.9%"). */
fun formatPercent(value: BigDecimal, locale: Locale): String {
    val rounded = value.setScale(1, RoundingMode.HALF_UP)
    val format = NumberFormat.getPercentInstance(locale)
    format.minimumFractionDigits = if (rounded < BigDecimal.ONE) 1 else 0
    format.maximumFractionDigits = 1
    return format.format(rounded.movePointLeft(2))
}

/**
 * 사람 수와 종족 수. 만부터는 언어에 맞게 줄인다("48.7만", "51.53M").
 *
 * 숫자는 네 자리까지 남기되 소수부는 두 자리를 넘지 않는다. 세 자리면("1.642만") 자릿수 구분처럼 읽힌다.
 */
fun formatCount(value: Long, locale: Locale): String {
    val integer = NumberFormat.getIntegerInstance(locale)
    if (value < 10_000) return integer.format(value)
    val separator = DecimalFormatSymbols.getInstance(locale).decimalSeparator
    val compact = compact(value, locale, digits = 4)
        .takeIf { it.substringAfter(separator, "").takeWhile(Char::isDigit).length <= 2 }
        ?: compact(value, locale, digits = 3)
    // 줄인 표기는 정수부가 네 자리여도 구분 기호를 넣지 않는다("5153만"). 넣을지는 언어의 정수 표기를 따른다.
    return Regex("[0-9]{4,}").replace(compact) { integer.format(it.value.toLong()) }
}

private fun compact(value: Long, locale: Locale, digits: Int): String {
    val format = CompactDecimalFormat.getInstance(locale, CompactDecimalFormat.CompactStyle.SHORT)
    format.minimumSignificantDigits = 1
    format.maximumSignificantDigits = digits
    return format.format(value)
}
