package com.product.istock.viewstate

import com.product.istock.model.LoginResponse

interface LoginViewState {

    fun showLoading()
    fun showSuccess(dlResponse: LoginResponse)
    fun showError(errorMsg: String)
}