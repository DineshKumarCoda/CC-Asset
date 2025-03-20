package com.product.istock.util

import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding

class BaseViewHolder<T>(
    private val binding: ViewBinding,
    private val expression: (T, ViewBinding, Int) -> Unit) : RecyclerView.ViewHolder(binding.root) {
    fun bind(item: T, position: Int) {
        expression(item, binding, position)
    }
}
