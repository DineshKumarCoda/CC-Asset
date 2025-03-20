package com.product.istock.ui.home

import android.Manifest
import android.app.Dialog
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.product.istock.*
import com.product.istock.activity.DashboardActivity
import com.product.istock.activity.LoginActivity
import com.product.istock.amazonApi.S3Uploader
import com.product.istock.commonApplication.iStockApplication
import com.product.istock.databinding.FragmentHomeBinding
import com.product.istock.model.UserDetailsResponse
import com.product.istock.ui.ScannerActivity
import com.product.istock.ui.dataclass.actionSelected
import com.product.istock.util.CommonUtils
import com.product.istock.util.SessionManager
import com.product.istock.view_model.BOMListViewModel
import com.product.istock.view_model.GetNounViewModel
import com.product.istock.view_model.GetQRViewModel
import com.product.istock.view_model.LocalMasterViewModel
import com.product.istock.view_model.PVDataViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.gun0912.tedpermission.PermissionListener
import com.gun0912.tedpermission.normal.TedPermission
import com.product.istock.util.CommonUtils.hideLoaderAlert
import com.product.istock.util.CommonUtils.showLoaderAlert
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode


@AndroidEntryPoint
class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    lateinit var viewModel: LocalMasterViewModel
    private var s3uploaderObj: S3Uploader? = null
    lateinit var pvDataViewModel: PVDataViewModel
    lateinit var bomViewModel: BOMListViewModel
    private var hasStartedActivity = false
    private val qrViewModel: GetQRViewModel by viewModels()
    private val getNounViewModel: GetNounViewModel by viewModels()
    lateinit var session: SessionManager
    private var backPressedOnce = false
    private val backPressTimeout = 2000L

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        val root: View = binding.root

        s3uploaderObj = S3Uploader(requireContext())
        session=SessionManager(context!!)
        viewModel = ViewModelProvider(this)[LocalMasterViewModel::class.java]
        pvDataViewModel = ViewModelProvider(this)[PVDataViewModel::class.java]
        bomViewModel = ViewModelProvider(this)[BOMListViewModel::class.java]
        pvDataViewModel.getPVData()
        updateData()
        observeViewModel()
        initToolbar()
        initViewClick()
        return root
    }


        private fun updateData() {
        val gson = Gson()
        val myType = object : TypeToken<UserDetailsResponse>() {}.type
        val userDetailsResponse = gson.fromJson<UserDetailsResponse>(iStockApplication.appPreference!!.KEY_USER_DETAILS, myType)

        try {
            binding.title.text = "Hello, " + userDetailsResponse.firstName + " " + userDetailsResponse.lastName + "!"
        }catch (e:Exception){
            e.printStackTrace()
        }

        val pendingItem = iStockApplication.pvDataModel.data.size
        val newItem = iStockApplication.pvDataModel.data.filter { s -> (s.isNewOne) }.size
        val completedItem = iStockApplication.pvDataCompletedModel.data.size
        val totalsize = pendingItem + completedItem

        binding.assignedItem.text = totalsize.toString()
        binding.completedItem.text = completedItem.toString()
        binding.newItem.text = newItem.toString()
        binding.pendingItem.text = pendingItem.toString()

    }


    private fun initViewClick() {
        binding.lnrAssignedItem.setOnClickListener {
            binding.physicalverification.post {
                binding.physicalverification.performClick()
            }
        }

        binding.lnrPendingItem.setOnClickListener {
            binding.physicalverification.post {
                binding.physicalverification.performClick()
            }
        }

        binding.lnrCompletedItem.setOnClickListener {
            binding.idSyncUp.post {
                binding.idSyncUp.performClick()
            }
        }

        binding.homeProfile.setOnClickListener {
            navigateWithBottomNavUpdate(R.id.action_nav_profile)
        }

        binding.physicalverification.setOnClickListener {
            navigateWithBottomNavUpdate(R.id.action_nav_verification)
        }

        binding.lnrNewlyClosedItem.setOnClickListener{
//            navigateWithBottomNavUpdate(R.id.action_nav_new)

        }

        binding.lnrCompletedItem.setOnClickListener {
            navigateWithBottomNavUpdate(R.id.action_nav_re_new)
        }


        binding.homeReport.setOnClickListener {
            navigateWithBottomNavUpdate(R.id.action_nav_report)
        }

        binding.idSyncUp.setOnClickListener {
            navigateWithBottomNavUpdate(R.id.action_nav_report_list)
        }

        binding.idDownload.setOnClickListener {
            TedPermission.create()
                .setPermissionListener(object : PermissionListener {
                    override fun onPermissionGranted() {
                        ScannerActivity.start(requireContext(), object : actionSelected {
                            override fun optionChosen(action: String, from: String) {
                                qrViewModel.getQRData(action)
                            }
                        })
                    }
                    override fun onPermissionDenied(deniedPermissions: List<String>) {}
                })
                .setDeniedMessage("If you reject permission,you can not use this service\n\nPlease turn on permissions at [Setting] > [Permission]")
                .setPermissions(
                    Manifest.permission.CAMERA,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION)
                .check()

        }

        binding.homeHelp.setOnClickListener {
            navigateWithBottomNavUpdate(R.id.action_nav_stock_help)
        }

        binding.toolbarHome.btnLogout.setOnClickListener {
            CommonUtils.showLogotPopup(requireContext())
        }

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner,object :
            OnBackPressedCallback(true){
            override fun handleOnBackPressed() {
                if (backPressedOnce) {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Exit")
                        .setMessage("Do you really want to exit?")
                        .setPositiveButton("Yes") { dialog, _ ->
                            if(iStockApplication.pvDataCompletedModel.data.isNotEmpty()) {
                                context?.let {
                                    CommonUtils.showAlert(it, "Please upload all completed item before you logout")
                                }
                                return@setPositiveButton
                            }else{
                                iStockApplication.appPreference!!.clearAppPreference()
                                LoginActivity.start(requireContext())
                            }
                            dialog.dismiss()
                        }
                        .setNegativeButton("No") { dialog, _ ->
                            dialog.dismiss()
                        }
                        .show()
                } else {
                    backPressedOnce = true
                    Toast.makeText(requireContext(), "Press back again to exit", Toast.LENGTH_SHORT).show()
                    Handler(Looper.getMainLooper()).postDelayed({
                        backPressedOnce = false
                    }, backPressTimeout)
                }
            }
        })

    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        EventBus.getDefault().register(this)

    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onNetworkChangeEvent(event: String) {
        if (event=="true") {
            binding.toolbarHome.selectIv!!.setImageResource(R.drawable.select_icon)
            Toast.makeText(requireContext(),"You are online!", Toast.LENGTH_SHORT).show()
        } else {
            binding.toolbarHome.selectIv!!.setImageResource(R.drawable.non_select_icon)
            Toast.makeText(requireContext(),"You are offline!", Toast.LENGTH_SHORT).show()
        }
    }



    private fun initToolbar() {
        binding.toolbarHome.btnMenu.setOnClickListener {
            (activity as DashboardActivity?)?.openDrawer()
        }
    }

    override fun onResume() {
        super.onResume()
        if(CommonUtils.isConnectedToInternet(requireContext())){
            binding.toolbarHome.selectIv!!.setImageResource(R.drawable.select_icon)
        }else{
            binding.toolbarHome.selectIv!!.setImageResource(R.drawable.non_select_icon)
        }
        hasStartedActivity=false
    }


    override fun onDestroyView() {
        super.onDestroyView()
        EventBus.getDefault().unregister(this)
        _binding = null
    }

    private fun observeViewModel() {
        getNounViewModel.showError.observe(this, Observer { isError ->
            Toast.makeText(requireActivity(), isError, Toast.LENGTH_SHORT).show()
        })

        getNounViewModel.showLoading.observe(this, Observer { isLoading ->
            if (isLoading){
                showLoaderAlert(requireContext(),"Loading....")
            }else{
                hideLoaderAlert()
            }
        })


        pvDataViewModel.showSuccess.observe(viewLifecycleOwner, Observer { countries ->
            countries?.let {
                iStockApplication.updatePVData(it).let {
                    print("data>>>>>>>>>>>>>>$it")
                    updateData()
                }
            }
        })


        pvDataViewModel.showError.observe(viewLifecycleOwner, Observer { isError ->
            Toast.makeText(requireContext(), isError, Toast.LENGTH_SHORT).show()
        })


        pvDataViewModel.showLoading.observe(viewLifecycleOwner, Observer { isLoading ->
            isLoading?.let {
                if (it){
                    showLoaderAlert(requireContext(),"Loading....")
                }else{
                    hideLoaderAlert()
                    lifecycleScope.launch {
                        try {
                            getNounViewModel.getAllDictionary().collectLatest {
                                if (iStockApplication.appPreference!!.KEY_All_Dict == "") {
                                    getNounViewModel.getDictionary()
                                }
                            }
                        } catch (e: SQLiteException) {
                            Log.e("SQLiteError", "Database query failed", e)
                        }
                    }
                }
            }
        })
    }


    private fun navigateWithBottomNavUpdate(actionId: Int) {
        findNavController().navigate(actionId)
        updateBottomNavigationView(actionId)
    }

    private fun updateBottomNavigationView(actionId: Int) {
        when (actionId) {
            R.id.nav_home -> {
                (activity as? DashboardActivity)?.binding?.appBarMain!!.includedMain.navigation.selectedItemId=R.id.nav_home
            }
            R.id.action_nav_verification -> {
                (activity as? DashboardActivity)?.binding?.appBarMain!!.includedMain.navigation.selectedItemId=R.id.nav_verification

            }
            R.id.action_nav_report -> {
                (activity as? DashboardActivity)?.binding?.appBarMain!!.includedMain.navigation.selectedItemId=R.id.nav_report

            }
            R.id.action_nav_report_list -> {
                (activity as? DashboardActivity)?.binding?.appBarMain!!.includedMain.navigation.selectedItemId=R.id.nav_report_list

            }
            R.id.action_nav_stock_help -> {
                (activity as? DashboardActivity)?.binding?.appBarMain!!.includedMain.navigation.selectedItemId=R.id.nav_stock_help

            }

            R.id.action_nav_profile -> {
                (activity as? DashboardActivity)?.binding?.appBarMain!!.includedMain.navigation.selectedItemId=R.id.nav_profile

            }
        }
    }

}