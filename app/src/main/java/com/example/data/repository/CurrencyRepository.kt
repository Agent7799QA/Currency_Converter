package com.example.data.repository

import com.example.data.local.CurrencyDao
import com.example.data.local.CurrencyEntity
import com.example.data.remote.CbrApiService
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Locale

class CurrencyRepository(
    private val apiService: CbrApiService,
    private val currencyDao: CurrencyDao
) {
    val currencies: Flow<List<CurrencyEntity>> = currencyDao.getAllCurrencies()

    suspend fun refreshRates(): Result<Unit> {
        return try {
            val response = apiService.getDailyRates()
            val timestamp = parseCbrTimestamp(response.timestamp)
            
            val entities = response.valute.values.map { valute ->
                CurrencyEntity(
                    charCode = valute.charCode,
                    id = valute.id,
                    numCode = valute.numCode,
                    name = valute.name,
                    nominal = valute.nominal,
                    value = valute.value,
                    previous = valute.previous,
                    lastUpdated = timestamp
                )
            }
            currencyDao.refreshCurrencies(entities)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseCbrTimestamp(timestampStr: String): Long {
        return try {
            // CBR timestamp looks like "2026-06-11T13:00:00+03:00"
            val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US)
            format.parse(timestampStr)?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }
}
