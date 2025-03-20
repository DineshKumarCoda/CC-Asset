package com.product.istock.view_model

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.product.istock.commonApplication.Constant
import com.product.istock.api.iStockService
import com.product.istock.database.ProjectDeo
import com.product.istock.commonApplication.iStockApplication
import com.product.istock.model.PVData
import com.product.istock.util.NetworkUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import javax.inject.Inject


@HiltViewModel
class GetQRViewModel @Inject constructor(private val database : ProjectDeo) : ViewModel() ,
    Constant {

    val mIStockService = iStockService().getUsersService()

    var job: Job? = null
    val exceptionHandler = CoroutineExceptionHandler { coroutineContext, throwable ->
        onError("Exception handled: ${throwable.localizedMessage}")
    }
    val showSuccess = MutableLiveData<PVData>()
    val showError = MutableLiveData<String?>()
    val showLoading = MutableLiveData<Boolean>()

    fun getQRData(code: String) {
        if (!NetworkUtils.isConnected(iStockApplication.appController!!)) {
            onError("Error : $check_connection_for_download ")
            return
        }

        showLoading.value = true
        job = CoroutineScope(Dispatchers.IO + exceptionHandler).launch {
            val response = mIStockService.getScannerData(code)
            withContext(Dispatchers.Main) {
                if (response.isSuccessful) {
                    response.body()?.let {
                        showSuccess.value = it
                    }
                } else {
                    onError("Error : ${response.message()} ")
                }
                showLoading.value = false

            }
        }

    }


    private fun onError(message: String) {
        showError.postValue(message)
        showLoading.postValue(false)
    }

    override fun onCleared() {
        super.onCleared()
        job?.cancel()
    }

}