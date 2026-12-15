package com.example.data

import android.util.Log
import com.example.model.SearchGroundingResult
import com.example.model.SearchSourceItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Grounded first-aid knowledge search.
 *
 * The Gemini API key is held only on the mt-dev.ir server; the app calls the
 * authenticated `/api/ai/search` proxy. If the proxy is unreachable we fall back
 * to the built-in Red Crescent knowledge base.
 */
class GeminiSearchService(
    private val baseUrl: String = "https://mt-dev.ir/api/",
    private val accessTokenProvider: () -> String = { "" }
) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val mediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun searchWithGrounding(userQuery: String): SearchGroundingResult = withContext(Dispatchers.IO) {
        val token = try {
            accessTokenProvider()
        } catch (_: Exception) {
            ""
        }
        if (token.isBlank()) {
            return@withContext getLocalGroundedAnswer(userQuery)
        }

        val endpoint = baseUrl.trimEnd('/') + "/ai/search"
        val requestBodyJson = JSONObject().apply { put("query", userQuery) }

        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $token")
            .post(requestBodyJson.toString().toRequestBody(mediaType))
            .build()

        try {
            val (isSuccessful, code, responseBody) = client.newCall(request).execute().use { response ->
                Triple(response.isSuccessful, response.code, response.body?.string() ?: "")
            }
            if (!isSuccessful) {
                Log.w("GeminiSearchService", "Proxy call failed with HTTP $code")
                return@withContext getLocalGroundedAnswer(userQuery)
            }

            val json = JSONObject(responseBody)
            val answerText = json.optString("answer", "")
            val sources = mutableListOf<SearchSourceItem>()
            val sourceArray = json.optJSONArray("sources")
            if (sourceArray != null) {
                for (i in 0 until sourceArray.length()) {
                    val item = sourceArray.optJSONObject(i) ?: continue
                    val title = item.optString("title", "منبع وب هلال احمر و امداد")
                    val uri = item.optString("uri", "https://rcs.ir")
                    if (uri.isNotBlank() && sources.none { it.uri == uri }) {
                        sources.add(SearchSourceItem(title = title, uri = uri))
                    }
                }
            }

            SearchGroundingResult(
                query = userQuery,
                answer = answerText.ifBlank { "اطلاعات امدادی هلال احمر برای این موضوع دریافت شد." },
                searchSources = sources
            )
        } catch (e: Exception) {
            Log.e("GeminiSearchService", "Error in searchWithGrounding", e)
            getLocalGroundedAnswer(userQuery)
        }
    }

    private fun getLocalGroundedAnswer(query: String): SearchGroundingResult {
        val q = query.lowercase()
        val (ans, sources) = when {
            q.contains("زلزله") || q.contains("زمین لرزه") -> {
                Pair(
                    "پروتکل رسمی هلال احمر هنگام زلزله: خونسردی خود را حفظ کنید. فوراً در مکان‌های امن (پناه گرفتن زیر میز محکم، کنار ستون‌ها، دور از پنجره‌ها و شیشه‌ها) پناه بگیرید. پس از پایان لرزش، شیر اصلی گاز و کنتور برق را قطع کرده و از راه‌پله به فضای باز بروید.",
                    listOf(
                        SearchSourceItem("پایگاه اطلاع‌رسانی جمعیت هلال احمر", "https://rcs.ir/quake-safety"),
                        SearchSourceItem("دستورالعمل جامع مقابله با بحران زلزله", "https://emdad.rcs.ir")
                    )
                )
            }
            q.contains("cpr") || q.contains("احیا") || q.contains("قلبی") -> {
                Pair(
                    "آخرین دستورالعمل احیای قلبی ریوی (CPR): نسبت ۳۰ ماساژ قفسه سینه به ۲ تنفس نجات‌بخش با ریتم ۱۰۰ الی ۱۲۰ بار در دقیقه و عمق ۵ الی ۶ سانتی‌متر در بزرگسالان. در صورت عدم تمایل به تنفس مصنوعی، ماساژ پیوسته Hands-Only را تا رسیدن اورژانس ۱۱۵ یا امداد هلال احمر ۱۱۲ ادامه دهید.",
                    listOf(
                        SearchSourceItem("راهنمای بین‌المللی احیای قلبی ریوی IFRC", "https://ifrc.org/first-aid"),
                        SearchSourceItem("معاونت آموزش و پژوهش هلال احمر", "https://edu.rcs.ir/cpr")
                    )
                )
            }
            q.contains("شماره") || q.contains("تلفن") || q.contains("تماس") -> {
                Pair(
                    "شماره‌های اضطراری ملی ایران: ۱۱۲ ندای امداد جمعیت هلال احمر (پاسخگویی ۲۴ ساعته در حوادث جاده‌ای، کوهستان و بلایای طبیعی حتی بدون سیمکارت)، ۱۱۵ اورژانس پزشکی، ۱۲۵ سازمان آتش‌نشانی و ۱۱۰ فوریت‌های پلیسی.",
                    listOf(
                        SearchSourceItem("سازمان امداد و نجات جمعیت هلال احمر", "https://relief.rcs.ir"),
                        SearchSourceItem("مرکز پاسخگویی اضطراری ۱۱۲", "https://rcs.ir/112")
                    )
                )
            }
            q.contains("خفگی") || q.contains("هایملیک") -> {
                Pair(
                    "راهنمای رفع خفگی: اگر مصدوم قادر به سرفه است، او را به سرفه تشویق کنید. در صورت عدم توانایی در تکلم یا تنفس، ۵ ضربه محکم به بین دو کتف بزنید، سپس پشت سر مصدوم ایستاده و مانور هایملیک (۵ فشار سریع رو به داخل و بالا به بالای ناف) را اجرا نمایید.",
                    listOf(
                        SearchSourceItem("پروتکل‌های رفع انسداد راه هوایی هلال احمر", "https://edu.rcs.ir/choking")
                    )
                )
            }
            else -> {
                Pair(
                    "براساس آخرین استانداردهای امدادی جمعیت هلال احمر: در هر سانحه نخست ایمنی محیط را بسنجید، با شماره ۱۱۲ تماس بگیرید و علائم حیاتی مصدوم (پاسخگویی و تنفس طبیعی) را ارزیابی فرمایید.",
                    listOf(
                        SearchSourceItem("پورتال ملی جمعیت هلال احمر جمهوری اسلامی ایران", "https://rcs.ir"),
                        SearchSourceItem("پایگاه آموزش‌های همگانی کمک‌های اولیه", "https://khadem.ir")
                    )
                )
            }
        }
        return SearchGroundingResult(
            query = query,
            answer = ans,
            searchSources = sources
        )
    }
}
