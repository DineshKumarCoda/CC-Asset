package com.product.istock.repo

import com.product.istock.commonApplication.BaseUseCase
import com.product.istock.api.iStockApi
import com.product.istock.model.LoginResponse
import io.reactivex.Observable
import javax.inject.Inject
import kotlin.collections.HashMap

class LoginRepository @Inject constructor(private val iStockApi: iStockApi): BaseUseCase<LoginResponse>() {
//
//    fun login(data: LoginRequest): Observable<LoginResponse> {
////        return iS/ockApi.login(data)
//    }

    override fun createObservable(data: HashMap<String, Any>?): Observable<LoginResponse> {
        TODO("Not yet implemented")
    }
}