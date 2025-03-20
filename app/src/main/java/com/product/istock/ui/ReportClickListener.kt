package com.product.istock.ui

import com.product.istock.model.PVData

interface ReportClickListener {
    fun itemClicked(data : PVData)
}