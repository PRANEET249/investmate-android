package com.investmate.app.data.remote

import com.investmate.app.domain.integrations.AmfiNavParser
import com.investmate.app.domain.integrations.AmfiNavRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class AmfiSearchOutcome(
    val records: List<AmfiNavRecord>,
    val sourceLabel: String
)

class AmfiNavService {

    companion object {
        private const val AMFI_NAV_URL = "https://www.amfiindia.com/spages/NAVAll.txt"

        private val OFFLINE_SAMPLE_FEED = """
            122639;INF879O01027;-;Parag Parikh Flexi Cap Fund;Direct;Growth;86.4215;27-Nov-2026
            120716;INF090I01JR0;-;UTI Nifty 50 Index Fund;Direct;Growth;178.9432;27-Nov-2026
            118989;INF179K01XQ0;-;HDFC Mid-Cap Opportunities Fund;Direct;Growth;194.1250;27-Nov-2026
            119598;INF200K01UT4;-;SBI Nifty Index Fund;Direct;Growth;224.6180;27-Nov-2026
            120503;INF846K01EW2;-;Axis ELSS Tax Saver Fund;Direct;Growth;106.3540;27-Nov-2026
        """.trimIndent()
    }

    suspend fun searchLiveAmfiNavs(query: String, limit: Int = 20): AmfiSearchOutcome = withContext(Dispatchers.IO) {
        val needle = query.trim().lowercase()
        try {
            val conn = (URL(AMFI_NAV_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 10000
                setRequestProperty("User-Agent", "InvestMate-Android/1.0")
            }

            if (conn.responseCode in 200..299) {
                val matches = mutableListOf<AmfiNavRecord>()
                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                    var line = reader.readLine()
                    while (line != null) {
                        val rec = AmfiNavParser.parseLine(line)
                        if (rec != null) {
                            val hit = needle.isEmpty() ||
                                rec.schemeName.lowercase().contains(needle) ||
                                rec.schemeCode == needle ||
                                rec.isinGrowth.lowercase().contains(needle)
                            if (hit) {
                                matches.add(rec)
                                if (matches.size >= limit) break
                            }
                        }
                        line = reader.readLine()
                    }
                }
                return@withContext AmfiSearchOutcome(matches, "Live AMFI India NAVAll.txt")
            }
        } catch (_: Exception) {
            // Fall back cleanly when offline
        }

        val fallback = AmfiNavParser.searchInFeed(OFFLINE_SAMPLE_FEED, query, limit)
        AmfiSearchOutcome(fallback, "Offline Reference Cache (Connect to Internet for live AMFI feed)")
    }
}