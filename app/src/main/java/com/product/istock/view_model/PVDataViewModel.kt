package com.product.istock.view_model


import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.product.istock.api.iStockService
import com.product.istock.commonApplication.Constant
import com.product.istock.commonApplication.iStockApplication
import com.product.istock.database.ProjectDeo
import com.product.istock.model.PVData
import com.product.istock.util.NetworkUtils
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class PVDataViewModel @Inject constructor(private val database : ProjectDeo) : ViewModel(), Constant {

    val mIStockService = iStockService().getUsersService()
    var job: Job? = null
    val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        onError("Exception handled: ${throwable.localizedMessage}")
    }

    val showSuccess = MutableLiveData<ArrayList<PVData>>()
    val getCurrentLocSuccess = MutableLiveData<PVData>()
    val showError = MutableLiveData<String?>()
    val showLoading = MutableLiveData<Boolean>()



    fun getPVDataFromServer(){
        if (NetworkUtils.isConnected(iStockApplication.appController!!)) {
            showLoading.value = true
            job = CoroutineScope(Dispatchers.IO + exceptionHandler).launch {
                val response = mIStockService.getPVData(iStockApplication.appPreference!!.KEY_USER_NAME)
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        response.body()?.let {
                            iStockApplication.updatePVData(it).let {
                                showSuccess.value = it
                            }
                        }

                    } else {
                        onError("Error : ${response.message()} ")
                    }
                    showLoading.value = false
                }
            }

        }else {
            onError("Error : $check_connection_for_download ")
        }
    }

    fun getPVData() {
        iStockApplication.pvDataModel.data.let {
            if (it.isEmpty()) {
                getPVDataFromServer()
            }else {
                showSuccess.value = it
            }
        }
    }

    fun getNewItem() {
        if (iStockApplication.appController != null && NetworkUtils.isConnected(iStockApplication.appController!!)) {
            showLoading.value = true
            viewModelScope.launch(Dispatchers.IO + exceptionHandler) {
                try {
                    val response = mIStockService.getNew(iStockApplication.appPreference!!.KEY_USER_NAME)
                    withContext(Dispatchers.Main) {
                        if (response.isSuccessful) {
                            val gson = Gson()
                            iStockApplication.appPreference!!.KEY_PVData_master = gson.toJson(response.body())
//                            getCurrentLocSuccess.value = response.body()
                            Log.d("API_RESPONSE", response.body()!!.string())
                        } else {
                            onError("Error : ${response.message()}")
                        }
                        showLoading.value = false
                    }
                } catch (e: Exception) {
                    Log.e("API_CALL", "API call failed", e)
                    withContext(Dispatchers.Main) {
                        showLoading.value = false
                    }
                }
            }
        }else{
            onError("Error : $check_connection_for_download ")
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