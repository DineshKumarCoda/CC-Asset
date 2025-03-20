package com.product.istock.api

import com.product.istock.commonApplication.iStockApplication
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class iStockService {
      private var BASE_URL ="https://prosol11.prosolonline.com/"
//    private val BASE_URL_WCB = "https://wcb.prosolonline.com/"
      private val BASE_URL_WCB ="https://adportsgroup.prosolonline.com/"
//    private val BASE_URL = "https://testing.prosolonline.com/"

    fun getUsersService(): iStockApi{
        val interceptor = HttpLoggingInterceptor()
        interceptor.setLevel(HttpLoggingInterceptor.Level.BODY)

        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.MINUTES)
            .readTimeout(10, TimeUnit.MINUTES)
            .writeTimeout(10, TimeUnit.MINUTES)    
            .addInterceptor(interceptor)
            .addInterceptor(OAuthInterceptor("Bearer", iStockApplication.appPreference!!.KEY_ACCESS_TOKEN))
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl( if (iStockApplication.isWCBURL) {BASE_URL_WCB}else {BASE_URL})
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        return retrofit.create(iStockApi::class.java)
    }


    fun getBaseUrl() : String{
        return  if (iStockApplication.isWCBURL) {BASE_URL_WCB}else {BASE_URL}
    }

}