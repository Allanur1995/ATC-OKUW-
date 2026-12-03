package com.example.data

import com.squareup.moshi.FromJson
import com.squareup.moshi.JsonQualifier
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import com.squareup.moshi.ToJson
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@Retention(AnnotationRetention.RUNTIME)
@Target(
    AnnotationTarget.VALUE_PARAMETER,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.FIELD,
    AnnotationTarget.FUNCTION
)
@JsonQualifier
annotation class FlexibleString

class FlexibleStringAdapter {
    @FromJson
    @FlexibleString
    fun fromJson(reader: JsonReader): String? {
        return when (reader.peek()) {
            JsonReader.Token.NULL -> reader.nextNull()
            JsonReader.Token.STRING -> reader.nextString()
            JsonReader.Token.NUMBER -> reader.nextString()
            JsonReader.Token.BOOLEAN -> reader.nextBoolean().toString()
            else -> {
                reader.skipValue()
                null
            }
        }
    }

    @ToJson
    fun toJson(writer: JsonWriter, @FlexibleString value: String?) {
        writer.value(value)
    }
}

data class MetarApiDto(
    val icaoId: String? = null,
    val rawOb: String? = null,
    @FlexibleString val wdir: String? = null,
    @FlexibleString val wspd: String? = null,
    @FlexibleString val temp: String? = null,
    @FlexibleString val dewp: String? = null,
    @FlexibleString val altim: String? = null,
    @FlexibleString val visib: String? = null,
    val fltCat: String? = null
)

data class TafApiDto(
    val icaoId: String? = null,
    val rawTAF: String? = null
)

interface AviationWeatherApiService {
    @GET("api/data/metar")
    suspend fun getMetars(
        @Query("ids") ids: String,
        @Query("format") format: String = "json"
    ): List<MetarApiDto>

    @GET("api/data/taf")
    suspend fun getTafs(
        @Query("ids") ids: String,
        @Query("format") format: String = "json"
    ): List<TafApiDto>
}

object AviationWeatherApi {
    private const val BASE_URL = "https://aviationweather.gov/"

    val moshi: Moshi by lazy {
        Moshi.Builder()
            .add(FlexibleStringAdapter())
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "ATCProTrainerUTAM/1.0")
                    .build()
                chain.proceed(req)
            }
            .build()
    }

    val service: AviationWeatherApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AviationWeatherApiService::class.java)
    }
}
