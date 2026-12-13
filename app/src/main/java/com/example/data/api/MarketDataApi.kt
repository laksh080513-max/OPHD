package com.example.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class YahooChartResponse(
    @Json(name = "chart") val chart: YahooChartData?
)

@JsonClass(generateAdapter = true)
data class YahooChartData(
    @Json(name = "result") val result: List<YahooChartResult>?,
    @Json(name = "error") val error: Any?
)

@JsonClass(generateAdapter = true)
data class YahooChartResult(
    @Json(name = "meta") val meta: YahooChartMeta?,
    @Json(name = "timestamp") val timestamp: List<Long>?,
    @Json(name = "indicators") val indicators: YahooChartIndicators?
)

@JsonClass(generateAdapter = true)
data class YahooChartMeta(
    @Json(name = "currency") val currency: String?,
    @Json(name = "symbol") val symbol: String?,
    @Json(name = "regularMarketPrice") val regularMarketPrice: Double?,
    @Json(name = "regularMarketChangePercent") val regularMarketChangePercent: Double?,
    @Json(name = "chartPreviousClose") val chartPreviousClose: Double?,
    @Json(name = "previousClose") val previousClose: Double?,
    @Json(name = "fiftyTwoWeekHigh") val fiftyTwoWeekHigh: Double?,
    @Json(name = "fiftyTwoWeekLow") val fiftyTwoWeekLow: Double?,
    @Json(name = "longName") val longName: String?,
    @Json(name = "shortName") val shortName: String?
)

@JsonClass(generateAdapter = true)
data class YahooChartIndicators(
    @Json(name = "quote") val quote: List<YahooChartQuote>?
)

@JsonClass(generateAdapter = true)
data class YahooChartQuote(
    @Json(name = "open") val open: List<Double?>?,
    @Json(name = "high") val high: List<Double?>?,
    @Json(name = "low") val low: List<Double?>?,
    @Json(name = "close") val close: List<Double?>?,
    @Json(name = "volume") val volume: List<Double?>?
)

@JsonClass(generateAdapter = true)
data class YahooQuoteResponse(
    @Json(name = "quoteResponse") val quoteResponse: YahooQuoteResponseData?
)

@JsonClass(generateAdapter = true)
data class YahooQuoteResponseData(
    @Json(name = "result") val result: List<YahooQuoteResult>?,
    @Json(name = "error") val error: Any?
)

@JsonClass(generateAdapter = true)
data class YahooQuoteResult(
    @Json(name = "symbol") val symbol: String,
    @Json(name = "regularMarketPrice") val regularMarketPrice: Double?
)

@JsonClass(generateAdapter = true)
data class YahooSearchResponse(
    @Json(name = "quotes") val quotes: List<YahooSearchQuote>?,
    @Json(name = "news") val news: List<YahooSearchNews>?
)

@JsonClass(generateAdapter = true)
data class YahooSearchNews(
    @Json(name = "uuid") val uuid: String?,
    @Json(name = "title") val title: String?,
    @Json(name = "publisher") val publisher: String?,
    @Json(name = "link") val link: String?,
    @Json(name = "providerPublishTime") val providerPublishTime: Long?
)

@JsonClass(generateAdapter = true)
data class YahooSearchQuote(
    @Json(name = "symbol") val symbol: String,
    @Json(name = "shortname") val shortname: String? = null,
    @Json(name = "longname") val longname: String? = null,
    @Json(name = "exchange") val exchange: String? = null,
    @Json(name = "exchDisp") val exchDisp: String? = null,
    @Json(name = "typeDisp") val typeDisp: String? = null,
    @Json(name = "sector") val sector: String? = null,
    @Json(name = "industry") val industry: String? = null
)

interface MarketDataApi {
    @GET("v8/finance/chart/{symbol}")
    suspend fun getChart(
        @Path("symbol") symbol: String,
        @Query("interval") interval: String = "1d",
        @Query("range") range: String = "1d"
    ): YahooChartResponse

    @GET("v7/finance/quote")
    suspend fun getYahooQuotes(@Query("symbols") symbols: String): YahooQuoteResponse

    @GET("v1/finance/search")
    suspend fun searchSymbols(
        @Query("q") query: String,
        @Query("quotesCount") quotesCount: Int = 20,
        @Query("newsCount") newsCount: Int = 0
    ): YahooSearchResponse
}

object MarketDataClient {
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/115.0.0.0 Safari/537.36")
                .header("Accept", "application/json")
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
            chain.proceed(request)
        }
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.NONE })
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    val yahooApi: MarketDataApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://query1.finance.yahoo.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MarketDataApi::class.java)
    }
}
