import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding
import com.product.istock.util.BaseViewHolder

class GenericRecyclerAdapter<T> : RecyclerView.Adapter<BaseViewHolder<T>>() {
    var listOfItems: MutableList<T>? = mutableListOf()
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    var expressionViewHolderBinding: ((T, ViewBinding, Int) -> Unit)? = null
    var expressionOnCreateViewHolder: ((ViewGroup) -> ViewBinding)? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BaseViewHolder<T> {
        return expressionOnCreateViewHolder?.let { it(parent) }
            ?.let { BaseViewHolder(it, expressionViewHolderBinding!!) }!!
    }

    override fun onBindViewHolder(holder: BaseViewHolder<T>, position: Int) {
        holder.bind(listOfItems!![position], position)
    }

    override fun getItemCount(): Int {
        return listOfItems?.size ?: 0
    }
}
