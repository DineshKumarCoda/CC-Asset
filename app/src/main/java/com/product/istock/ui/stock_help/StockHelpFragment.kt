package com.product.istock.ui.stock_help

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import com.product.istock.activity.DashboardActivity
import com.product.istock.R
import com.product.istock.activity.SearchApiActivity
import com.product.istock.commonApplication.iStockApplication
import com.product.istock.databinding.FragmentStockHelpBinding
import com.product.istock.searchAI.AiSearchApiClient
import com.product.istock.searchAI.Data
import com.product.istock.searchAI.SeachDataClickListener
import com.product.istock.searchAI.SearchRequest
import com.product.istock.ui.BaseFragment
import com.product.istock.util.CommonUtils
import com.product.istock.util.CommonUtils.hideLoaderAlert
import com.product.istock.util.CommonUtils.showAlert
import com.product.istock.util.CommonUtils.showLoaderAlert
import com.product.istock.util.NetworkUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
@AndroidEntryPoint
class StockHelpFragment : BaseFragment(),SeachDataClickListener {
    private var _binding: FragmentStockHelpBinding? = null
    private val binding get() = _binding!!

    private var data=ArrayList<Data>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?): View {
        _binding = FragmentStockHelpBinding.inflate(inflater, container, false)
        initToolbor()
        initRecyclerView(data)
        return binding.root
    }

    private fun initRecyclerView(dataResult:ArrayList<Data>) {

        binding.totalTxt.text = getString(R.string.total_count) + " ( "+dataResult.size+" )"

        if (dataResult.isEmpty()){
            binding.noDataTxt.visibility=View.VISIBLE
        }else{
            binding.noDataTxt.visibility=View.GONE
        }
        binding.helpRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        val adapter = StockHelpAdapter(dataResult,this)
        binding.helpRecyclerView.adapter = adapter
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        EventBus.getDefault().register(this)
    }


    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onNetworkChangeEvent(event: String) {
        if (event=="true") {
            binding.toolbarStockHelp.selectIv!!.setImageResource(R.drawable.select_icon)
            Toast.makeText(requireContext(),"You are online!", Toast.LENGTH_SHORT).show()
        } else {
            binding.toolbarStockHelp.selectIv!!.setImageResource(R.drawable.non_select_icon)
            Toast.makeText(requireContext(),"You are offline!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        if(CommonUtils.isConnectedToInternet(requireContext())){
            binding.toolbarStockHelp.selectIv!!.setImageResource(R.drawable.select_icon)
        }else{
            binding.toolbarStockHelp.selectIv!!.setImageResource(R.drawable.non_select_icon)
        }

    }


    override fun onDestroyView() {
        super.onDestroyView()
        EventBus.getDefault().unregister(this)
        _binding = null
    }

    private fun initToolbor() {


        binding.toolbarStockHelp.toolbarTitle.text = resources.getText(R.string.searchAI)
        binding.toolbarStockHelp.btnBack.visibility = View.VISIBLE
        binding.toolbarStockHelp.btnMenu.visibility = View.GONE
        binding.toolbarStockHelp.btnLogout.visibility = View.GONE

        binding.toolbarStockHelp.btnBack.setOnClickListener {
            (activity as DashboardActivity?)?.backClicked()
        }

        binding.idSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (s.isNullOrEmpty()) {
                    binding.idClear.visibility = View.GONE  // Hide the search icon
                } else {
                    binding.idClear.visibility = View.VISIBLE  // Show the search icon
                }
            }

            override fun afterTextChanged(s: Editable?) {}
        })



        binding.idSearch.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)) {
                performSearch()
                true
            } else {
                false
            }
        }

        binding.idClear.setOnClickListener {
            binding.idSearch.text.clear()
            data.clear()
            initRecyclerView(data)
        }

    }

    private fun performSearch() {
        val query =  binding.idSearch.text.toString().trim()
        if (query.isNotEmpty()) {
            hitAiSearchApi(query)
        } else {
            Toast.makeText(requireContext(), "Please enter a search term", Toast.LENGTH_SHORT).show()
        }
    }
    private fun hitAiSearchApi(query: String) {
        if (NetworkUtils.isConnected(iStockApplication.appController!!)){
            showLoaderAlert(requireContext(), "Loading....")

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val requestBody = SearchRequest(query)
                    val response = AiSearchApiClient.apiService.search(requestBody)
                    if (response.isSuccessful) {
                        val searchResults = response.body()
                        Log.d("AI Search Success", searchResults.toString())
                        withContext(Dispatchers.Main) {
                            if (searchResults?.data.isNullOrEmpty()) {
                                data.clear()
                                initRecyclerView(data)
                                Toast.makeText(requireContext(), "No results found!", Toast.LENGTH_SHORT).show()
                            } else {
                                initRecyclerView(searchResults!!.data)
                            }
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(requireContext(), "Search failed! Try again.", Toast.LENGTH_SHORT).show()
                        }
                        Log.e("AI Search Error", "Failed to fetch results")
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                    Log.e("AI Search Exception", e.message.toString())
                }finally {
                    withContext(Dispatchers.Main) {
                       hideLoaderAlert()
                    }
                }
            }
        }else{
            showAlert(requireContext(),"Please Check Your Internet Connection!!")
        }
    }

    override fun itemClicked(data: Data) {
        SearchApiActivity.start(requireContext(),data)

    }

}