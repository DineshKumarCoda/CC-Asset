package com.product.istock.ui.verification

import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.product.istock.R
import com.product.istock.commonApplication.Constant
import com.product.istock.databinding.ItemReportNewBinding
import com.product.istock.model.PVData
import com.product.istock.ui.ReportClickListener



class VerificationReportAdapter(
    private val mList:ArrayList<PVData>,
    private val listener: ReportClickListener) :
    RecyclerView.Adapter<VerificationReportAdapter.ViewHolder>(), Constant {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemReportNewBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        with(holder) {
            with(mList[position]) {

                if (mList[position].itemType=="New"){
                    binding.baseCardview.setBackgroundResource(R.drawable.ic_bg_green)
                }

                binding.oldTagText.text = this.itemcode
                if (this.dataCollection!!.isNotEmpty()){
                    binding.oldTagNoValue.text = this.dataCollection!![0].observation
                }
                if (pvStatus!=null){
                    binding.oldTagNoDiscription.text ="Status : "+ this.pvStatus
                    Log.e("PVstatus",this.pvStatus!!)
                }
                binding.idDescriptionContent.text = this.materialDesc

                binding.baseCardview.setOnClickListener {
                    val itemselected = mList[position]
                    listener.itemClicked(itemselected)
                }

                binding.conatner4.setOnClickListener {
                    val itemselected = mList[position]
                    listener.itemClicked(itemselected)
                }
            }
        }
    }

    fun addItems(newItems: ArrayList<PVData>) {
        val startIndex = mList.size
        mList.addAll(newItems) // Append new items to the existing ArrayList
        notifyItemRangeInserted(startIndex, newItems.size) // Notify the adapter of the changes
    }

    override fun getItemCount(): Int {
        return mList.size
    }

    inner class ViewHolder(val binding: ItemReportNewBinding) : RecyclerView.ViewHolder(binding.root)

}
