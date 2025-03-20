package com.product.istock.ui.bottomsheet

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import com.product.istock.commonApplication.Constant
import com.product.istock.activity.ItemSelectedForNoune
import com.product.istock.databinding.BottomSheetFunctionalBinding
import com.product.istock.model.*
import com.product.istock.ui.verification.adapter.*
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ChooseModifierBottomsheet(
    internal var type: String,
    var data: ArrayList<AttributesItem>,
    var param: ItemSelectedForNoune
) : BottomSheetDialogFragment(), Constant {
    private var job: Job? = null

    private lateinit var buisnessAdapter: GetModifierAdapter

    private var _binding: BottomSheetFunctionalBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?): View {
        _binding = BottomSheetFunctionalBinding.inflate(inflater, container, false)

        binding.progressbar.visibility = View.VISIBLE

        binding.idTitle.text = type

        job=CoroutineScope(Dispatchers.Main ).launch{
            delay(2000)
            initRecyclerView()
        }

        return binding.root
    }


    private fun initRecyclerView() {
        if (isAdded) { // Ensure the fragment is still attached
            binding.helpRecyclerView.layoutManager = LinearLayoutManager(requireContext())
            buisnessAdapter = GetModifierAdapter(data, param)
            binding.helpRecyclerView.adapter = buisnessAdapter
            binding.progressbar.visibility = View.GONE
        } else {
            // Log or handle the case where the fragment is no longer attached
            Log.e(TAG, "Fragment not attached to context. RecyclerView initialization skipped.")
        }
    }

    companion object {
        const val TAG = "ModalBottomSheet"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        job?.cancel() // Cancel coroutine to avoid accessing destroyed views
        _binding = null
    }
}

