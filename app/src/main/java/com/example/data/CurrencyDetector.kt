package com.example.data

import android.content.Context
import android.telephony.TelephonyManager
import com.example.model.CurrencyOption
import java.util.Currency
import java.util.Locale

data class DetectedCurrency(
  val option: CurrencyOption,
  val customSymbol: String,
  val isoCode: String,
  val source: String,
)

object CurrencyDetector {

  private val isoToSymbolFallback =
    mapOf(
      "USD" to "$",
      "INR" to "₹",
      "EUR" to "€",
      "GBP" to "£",
      "BDT" to "৳",
      "JPY" to "¥",
      "CNY" to "¥",
      "CAD" to "C$",
      "AUD" to "A$",
      "NZD" to "NZ$",
      "SGD" to "S$",
      "HKD" to "HK$",
      "MYR" to "RM",
      "PKR" to "Rs",
      "LKR" to "Rs",
      "NPR" to "Rs",
      "AED" to "AED",
      "SAR" to "SAR",
      "QAR" to "QAR",
      "KWD" to "KD",
      "CHF" to "CHF",
      "SEK" to "kr",
      "NOK" to "kr",
      "DKK" to "kr",
      "ZAR" to "R",
      "BRL" to "R$",
      "MXN" to "MX$",
      "KRW" to "₩",
      "IDR" to "Rp",
      "THB" to "฿",
      "VND" to "₫",
      "PHP" to "₱",
      "TRY" to "₺",
      "NGN" to "₦",
      "EGP" to "E£",
      "RUB" to "₽",
      "PLN" to "zł",
    )

  fun detectDeviceCurrency(context: Context): DetectedCurrency {
    val tm = runCatching {
      context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    }.getOrNull()

    val networkIso = tm?.networkCountryIso?.trim()?.uppercase(Locale.ROOT).orEmpty()
    if (networkIso.length == 2) {
      resolveFromCountryIso(networkIso, source = "Network")?.let { return it }
    }

    val simIso = tm?.simCountryIso?.trim()?.uppercase(Locale.ROOT).orEmpty()
    if (simIso.length == 2) {
      resolveFromCountryIso(simIso, source = "SIM")?.let { return it }
    }

    val configLocale =
      runCatching {
        context.resources.configuration.locales.get(0)
      }.getOrNull() ?: Locale.getDefault()

    resolveFromLocale(configLocale, source = "Device Locale")?.let { return it }

    return resolveFromLocale(Locale.getDefault(), source = "System Locale")
      ?: DetectedCurrency(
        option = CurrencyOption.USD,
        customSymbol = "$",
        isoCode = "USD",
        source = "Default",
      )
  }

  internal fun resolveFromCountryIso(countryIso: String, source: String): DetectedCurrency? {
    val cleanIso = countryIso.trim().uppercase(Locale.ROOT)
    if (cleanIso.length != 2 || !cleanIso.all { it in 'A'..'Z' }) return null
    val locale = Locale.Builder().setLanguage("en").setRegion(cleanIso).build()
    return resolveFromLocale(locale, source)
  }

  internal fun resolveFromLocale(locale: Locale, source: String): DetectedCurrency? {
    val currency = runCatching { Currency.getInstance(locale) }.getOrNull() ?: return null
    val code = currency.currencyCode.uppercase(Locale.ROOT)
    val mapped =
      when (code) {
        "USD" -> CurrencyOption.USD
        "INR" -> CurrencyOption.INR
        "EUR" -> CurrencyOption.EUR
        "GBP" -> CurrencyOption.GBP
        "BDT" -> CurrencyOption.BDT
        "JPY" -> CurrencyOption.JPY
        else -> CurrencyOption.CUSTOM
      }
    val rawSymbol =
      isoToSymbolFallback[code]
        ?: currency.getSymbol(locale).takeIf { it.isNotBlank() && it.length <= 4 }
        ?: code.take(4)
    val symbol = if (mapped == CurrencyOption.CUSTOM) rawSymbol.take(4) else mapped.symbol
    return DetectedCurrency(
      option = mapped,
      customSymbol = symbol,
      isoCode = code,
      source = source,
    )
  }
}
