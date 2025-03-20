package com.product.istock.internetChecking

interface NetworkCallBack {
    fun onReceive(isInternetPresent: Boolean)
}