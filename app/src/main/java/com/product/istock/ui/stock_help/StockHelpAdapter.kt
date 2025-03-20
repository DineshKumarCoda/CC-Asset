package com.product.istock.ui.stock_help

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.product.istock.R
import com.product.istock.searchAI.Data
import com.product.istock.searchAI.SeachDataClickListener
import com.product.istock.ui.ReportClickListener

class StockHelpAdapter (private val mList: List<Data>,
                        private val listener: SeachDataClickListener) : RecyclerView.Adapter<StockHelpAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_help, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = mList[position]
        holder.noun.text=item.Noun
        holder.modifier.text=item.Modifier
        holder.shortDes.text=item.Shortdesc
        holder.longDes.text=item.Longdesc

        holder.baseCardview.setOnClickListener {
            val itemselected = mList[position]
            listener.itemClicked(itemselected)
        }


    }

    override fun getItemCount(): Int {
        return mList.size
    }

    class ViewHolder(ItemView: View) : RecyclerView.ViewHolder(ItemView) {
        val noun: TextView = itemView.findViewById(R.id.noun_value_txt)
        val modifier: TextView = itemView.findViewById(R.id.idModifier)
        val shortDes: TextView = itemView.findViewById(R.id.idDescriptionContent)
        val longDes : TextView = itemView.findViewById(R.id.idLongDescriptionContent)
        val baseCardview : MaterialCardView = itemView.findViewById(R.id.base_cardview)
    }
}