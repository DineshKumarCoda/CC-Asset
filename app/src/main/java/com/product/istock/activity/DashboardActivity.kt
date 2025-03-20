package com.product.istock.activity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.View
import android.view.ViewAnimationUtils
import android.view.animation.BounceInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.navigation.NavController
import androidx.navigation.Navigation
import androidx.navigation.findNavController
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.product.istock.R
import com.product.istock.databinding.ActivityDashboardBinding
import com.product.istock.util.CommonUtils
import com.google.android.material.navigation.NavigationView
import com.google.android.material.textview.MaterialTextView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.product.istock.commonApplication.iStockApplication
import com.product.istock.model.UserDetailsResponse
import dagger.hilt.android.AndroidEntryPoint


@AndroidEntryPoint
class DashboardActivity : AppCompatActivity()  {
    private lateinit var appBarConfiguration: AppBarConfiguration
    lateinit var binding: ActivityDashboardBinding
    private lateinit var navController: NavController

    companion object {
        fun start(caller: Context){
            val intent = Intent(caller, DashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            caller.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.appBarMain.toolbar)

        val navView: NavigationView = binding.navView

        navController = Navigation.findNavController(this, R.id.nav_host_fragment_content_main)

        navController.addOnDestinationChangedListener { controller, destination, arguments ->
            binding.appBarMain.includedMain.navigation.menu.findItem(destination.id)?.isChecked = true
        }

        val gson = Gson()
        val myType = object : TypeToken<UserDetailsResponse>() {}.type
        val userDetailsJson = iStockApplication.appPreference!!.KEY_USER_DETAILS

        if (userDetailsJson.isNullOrEmpty()) {
            Log.e("Error", "KEY_USER_DETAILS is null or empty")
        } else {
            val userDetailsResponse: UserDetailsResponse? = try {
                gson.fromJson<UserDetailsResponse>(userDetailsJson, myType)
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }

            userDetailsResponse?.let {
                val headerView = binding.navView.getHeaderView(0) // Access the header view
                val userNameTxt = headerView.findViewById<MaterialTextView>(R.id.userName_txt)

                if (userNameTxt != null) {
                    userNameTxt.text = "${it.firstName} ${it.lastName}"
                } else {
                    Log.e("Error", "userName_txt is null. Check your layout.")
                }
            } ?: run {
                Log.e("Error", "UserDetailsResponse is null")
            }
        }

        binding.consLogout.setOnClickListener {
            CommonUtils.showLogotPopup(this@DashboardActivity)
        }


        appBarConfiguration = AppBarConfiguration(setOf(
            R.id.nav_home, R.id.nav_profile, R.id.nav_verification,
            R.id.nav_report_list, R.id.nav_stock_master),binding.drawerLayout)

        setupActionBarWithNavController(navController, appBarConfiguration)
        navView.setupWithNavController(navController)

        binding.appBarMain.includedMain.navigation.setupWithNavController(navController)
        binding.appBarMain.includedMain.navigation.itemIconTintList = null

        binding.appBarMain.includedMain.navigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    navController.navigate(R.id.nav_home)
                    true
                }
                R.id.nav_profile -> {
                    navController.navigate(R.id.nav_profile)
                    true
                }
                R.id.nav_verification -> {
                    navController.navigate(R.id.nav_verification)
                    true
                }

                R.id.nav_report_list -> {
                    navController.navigate(R.id.nav_report_list)
                    true
                }

                else -> false
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main, menu)
        return true
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }

    fun openDrawer() {
        val drawerView = binding.navView
        drawerView.visibility = View.INVISIBLE // Start hidden

        // Get the center of the view
        val centerX = drawerView.width / 2
        val centerY = drawerView.height / 2
        val endRadius = Math.hypot(centerX.toDouble(), centerY.toDouble()).toFloat()

        val revealAnimation = ViewAnimationUtils.createCircularReveal(
            drawerView, centerX, centerY, 0f, endRadius
        )
        revealAnimation.duration = 600
        drawerView.visibility = View.VISIBLE
        revealAnimation.start()

        binding.drawerLayout.openDrawer(GravityCompat.START)
    }


    fun backClicked(){
        onBackPressed()
    }


    override fun onBackPressed() {
        if (navController.currentDestination?.id == R.id.nav_home) {
            super.onBackPressed()
        } else {
            navController.navigate(R.id.nav_home)
        }
    }
}