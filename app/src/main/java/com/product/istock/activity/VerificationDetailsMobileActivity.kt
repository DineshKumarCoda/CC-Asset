package com.product.istock.activity

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognizerIntent
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.widget.AdapterView
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.core.app.ActivityCompat
import androidx.core.content.ContentProviderCompat.requireContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.databinding.ObservableChar
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.product.istock.BuildConfig
import com.product.istock.commonApplication.CommonInterface
import com.product.istock.R
import com.product.istock.databinding.ActivityVerificationDetailsMobileBinding
import com.product.istock.commonApplication.iStockApplication
import com.product.istock.model.*
import com.product.istock.ui.ScannerActivity
import com.product.istock.ui.bottomsheet.*
import com.product.istock.ui.dataclass.CustomAdapter
import com.product.istock.ui.dataclass.CustomBottomSheetDialogFragment
import com.product.istock.ui.dataclass.ImageClass
import com.product.istock.ui.dataclass.actionSelected
import com.product.istock.ui.verification.BOMPageAdapter
import com.product.istock.ui.verification.FuntionalLocationFragment
import com.product.istock.ui.verification.adapter.AttributesAdapter
import com.product.istock.ui.verification.adapter.NumberAdapter
import com.product.istock.ui.verification.itemClicked
import com.product.istock.util.CommonUtils
import com.product.istock.util.CustomSpinnerAdapter
import com.product.istock.util.NetworkUtils
import com.product.istock.util.SessionManager
import com.product.istock.util.UriWithDate
import com.product.istock.view_model.*
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.auth.oauth2.GoogleCredentials
import com.google.cloud.translate.Translate
import com.google.cloud.translate.TranslateOptions
import com.google.cloud.vision.v1.AnnotateImageRequest
import com.google.cloud.vision.v1.Feature
import com.google.cloud.vision.v1.Image
import com.google.cloud.vision.v1.ImageAnnotatorClient
import com.google.cloud.vision.v1.ImageAnnotatorSettings
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.protobuf.ByteString
import com.gun0912.tedpermission.PermissionListener
import com.gun0912.tedpermission.normal.TedPermission
import com.product.istock.searchAI.AiSearch
import com.product.istock.searchAI.AiSearchApiClient
import com.product.istock.util.CommonUtils.hideLoaderAlert
import com.product.istock.util.CommonUtils.showAlert
import com.product.istock.util.CommonUtils.showLoaderAlert
import com.product.istock.util.LocationConverter
import dagger.hilt.android.AndroidEntryPoint
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.resolution
import jxl.Workbook
import jxl.format.Colour
import jxl.write.Label
import jxl.write.WritableCell
import jxl.write.WritableCellFormat
import jxl.write.WritableFont
import jxl.write.WritableSheet
import jxl.write.WritableWorkbook
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.*

@AndroidEntryPoint
class VerificationDetailsMobileActivity : BaseActivity(), actionSelected, itemClicked {
    lateinit var binding: ActivityVerificationDetailsMobileBinding
    var data: GetAllMasterDataResponse? = null

    var dropDownVisibility = ObservableChar('1')
    var observableCorrosion = ObservableChar('n')
    var observableDamage = ObservableChar('n')
    var observableLeakage = ObservableChar('n')
    var observableVibration = ObservableChar('n')
    var observableTemperature = ObservableChar('n')
    var observableSmell = ObservableChar('n')
    var observableNoise = ObservableChar('n')
    var mFunctional = ObservableChar('n')
    lateinit var context: Context
    private lateinit var locationManager: LocationManager
    private var currentLocation: Location? = null
    private lateinit var fusedLocationProviderClient: FusedLocationProviderClient
    private var uri: Uri? = null
    private lateinit var session: SessionManager
    private lateinit var speechResultLauncher: ActivityResultLauncher<Intent>
    private var targetTextView: EditText? = null
    private val options = arrayOf("Yes", "No")

    lateinit var viewModel: GetAllMasterViewModel
    lateinit var fileUploadViewModel: FileUploadViewModel
    private val siteViewModel: GetStatusViewModel by viewModels()
    private val locationViewModel: LocationHierarchyViewModel by viewModels()
    private val classificationViewModel: ClassificationHierarchyViewModel by viewModels()
    private var isRecording: Boolean = false
    private lateinit var recordFilePath: String
    private lateinit var mediaRecorder: MediaRecorder
    private val REQUEST_RECORD_AUDIO_PERMISSION = 200
    private var elapsedTime = 0L
    private val handler = Handler(Looper.getMainLooper())
    var capturedImage: File? = null
    private var progressDialog: AlertDialog? = null


    private val updateTimerRunnable = object : Runnable {
        override fun run() {
            elapsedTime += 1
            val minutes = elapsedTime / 60
            val seconds = elapsedTime % 60
            binding.tvTimer.text = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
            handler.postDelayed(this, 1000)
        }
    }

    private var permissions: Array<String> = arrayOf(Manifest.permission.RECORD_AUDIO)
    private var mAction: String = ""
    private var mCameraOrGallery: String = ""
    private val imageDeta = ImageClass()
    private val nounList: ArrayList<NounTable> = ArrayList()
    private val getNounViewModel: GetNounViewModel by viewModels()




    private val activityLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == Activity.RESULT_OK) {

                lifecycleScope.launch(Dispatchers.Main) {
                    showLoaderAlert(this@VerificationDetailsMobileActivity,"Loading....")
                    try {
                        val uri = if (mCameraOrGallery == GALLERYTEXT) {
                            it.data?.data ?: return@launch
                        } else {
                            imageDeta.uri ?: return@launch
                        }

                        withContext(Dispatchers.IO) {
                            saveImageToLast15DaysFolder(uri, mPVData.itemcode!!)
                        }


                        getContactBitmapFromURI(iStockApplication.appController!!, uri)?.let { it1 ->
                            saveBitmapIntoSDCardImage(it1).let {
                                lifecycleScope.launch {
                                    Compressor.compress(this@VerificationDetailsMobileActivity, it).let {
                                        if (NetworkUtils.isConnected(this@VerificationDetailsMobileActivity)) {
                                            fileUploadViewModel.uploadFile(it.name, it)
                                            if (mAction == NAMEPLATE) {
                                                processImage(uri)
//                                                recognizeText(InputImage.fromFilePath(this@VerificationDetailsMobileActivity, uri))
                                            }else if(mAction == NAMEPLATE1){
                                                processImage(uri)
//                                                recognizeText(InputImage.fromFilePath(this@VerificationDetailsMobileActivity, uri))
                                            }
                                        }else {
                                            when (mAction) {
                                                ASSETS -> {
                                                    mPVData.assetImages.assetImage.add(it.absolutePath)
                                                    loadRecyclerView(mAction)
                                                }

                                                ASSETSMAXIMO -> {
                                                    mPVData.assetImages.matImgs.add(it.absolutePath)
                                                    loadRecyclerView(mAction)
                                                }

                                                NAMEPLATE -> {
                                                    mPVData.assetImages.namePlateImge!!.add(it.absolutePath)
                                                    loadRecyclerView(mAction)
                                                    recognizeText(InputImage.fromFilePath(this@VerificationDetailsMobileActivity, uri))
                                                }

                                                NAMEPLATE1 -> {
                                                    mPVData.assetImages.namePlateImgeTwo.add(it.absolutePath)
                                                    loadRecyclerView(mAction)
                                                    recognizeText(InputImage.fromFilePath(this@VerificationDetailsMobileActivity, uri))
                                                }

                                                addOldTag -> {
                                                    mPVData.assetImages.oldTagImage!!.add(it.absolutePath)
                                                    loadRecyclerView(mAction)
                                                }

                                                addnewTag -> {
                                                    mPVData.assetImages.newTagImage.add(it.absolutePath)
                                                    loadRecyclerView(mAction)
                                                }

                                                captureCorrosion -> {
                                                    mPVData.assetCondition!!.corrosionImage.add(it.absolutePath)
                                                    loadRecyclerView(mAction)
                                                }

                                                captureDamage -> {
                                                    mPVData.assetCondition!!.damageImage.add(it.absolutePath)
                                                    loadRecyclerView(mAction)
                                                }

                                                captureLeakage -> {
                                                    mPVData.assetCondition!!.leakageImage.add(it.absolutePath)
                                                    loadRecyclerView(mAction)
                                                }

                                                captureTemprature -> {
                                                    mPVData.assetCondition!!.temparatureImage.add(it.absolutePath)
                                                    loadRecyclerView(mAction)
                                                }
                                            }

                                        }
                                    }
                                }
                            }
                        }
                    }catch (e: Exception) {
                        CommonUtils.showLog("Error: ${e.message}")
                    } finally {
                        // STEP 3: Hide Loader after completion
                        hideLoaderAlert()
                    }

                }
            }
        }


    var isneedtoSave = true

    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1000
        var mPVData = PVData()
        fun start(caller: Context, data: PVData) {
            val intent = Intent(caller, VerificationDetailsMobileActivity::class.java)
            mPVData = data
            caller.startActivity(intent)
        }
        val headers = listOf("Description","AssetNumber","Noun","Modifier","Attribute" ,
            "Existing Values","New Values", "Asset Images", "NamePlate1 Image", "NamePlate1 Text", "NamePlate2 Image",
            "NamePlate2 Text", "PV Remark", "Rework Remark", "Latitude", "Longitude", "OldTag Image",
            "OldTag Barcode", "NewTag Image","NewTag Barcode","Equipment Name","Equipment ModelNo",
            "Equipment TagNo","Equipment SerialNo","Additional information",
            "Corrosion","Damage","Leakage","Vibration","Temperature","Smell","Noise","Remark","Corrosion Image",
            "Damage Image","Leakage Image","Temperature Image")

    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVerificationDetailsMobileBinding.inflate(layoutInflater)
        EventBus.getDefault().register(this)
        viewModel = ViewModelProvider(this)[GetAllMasterViewModel::class.java]
        fileUploadViewModel = ViewModelProvider(this)[FileUploadViewModel::class.java]

        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager

        session= SessionManager(this)

        context = this

        speechResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                val matches = result.data!!.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                if (!matches.isNullOrEmpty()) {
                    val recognizedText = matches[0].uppercase(Locale.getDefault())
                    targetTextView?.append(" $recognizedText") // Append the new recognized text to the TextView
                }
            }
        }


        setContentView(binding.root)
        setViewClick()
        isLocationEnabled()
        observeViewModel()
        initViewPager()
        initRecyclerView()
        loadRecyclerView(ASSETS)
        loadRecyclerView(ASSETSMAXIMO)
        loadRecyclerView(NAMEPLATE)
        loadRecyclerView(NAMEPLATE1)
        loadRecyclerView(addOldTag)
        loadRecyclerView(addnewTag)
        loadRecyclerView(captureCorrosion)
        loadRecyclerView(captureDamage)
        loadRecyclerView(captureLeakage)
        loadRecyclerView(captureTemprature)
        loadRecyclerView(captureLeakageVideo)
        loadRecyclerView(captureTempratureVideo)
        initSpinner()
        updateData()

        binding.viewModel = this
    }

    var idAssetAvailabilitySpinnerSelected = false
    var idExistingBarCodeSpinnerSelected = false


    private fun initSpinner() {
        val adapter1: CustomSpinnerAdapter = CustomSpinnerAdapter(this, options.toMutableList())
        val adapter2: CustomSpinnerAdapter = CustomSpinnerAdapter(this, options.toMutableList())


        binding.idAssetAvailabilitySpinner.adapter = adapter1
        binding.idExistingBarCodeSpinner.adapter = adapter2


        binding.idAssetAvailability.setOnClickListener {
            binding.idAssetAvailabilitySpinner.post {
                idAssetAvailabilitySpinnerSelected = true
                binding.idAssetAvailabilitySpinner.performClick()
            }
        }

        binding.idExistingBarCode.setOnClickListener {
            binding.idExistingBarCodeSpinner.post {
                idExistingBarCodeSpinnerSelected = true
                binding.idExistingBarCodeSpinner.performClick()
            }
        }



        binding.idAssetAvailabilitySpinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long) {

                    if (idAssetAvailabilitySpinnerSelected){
                        mPVData.availabilityofAsset = if (position == 0){"Yes"}else{"No"}
                        updateData()
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                    idAssetAvailabilitySpinnerSelected = false
                }

            }

        binding.idExistingBarCodeSpinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long) {
                    if (idExistingBarCodeSpinnerSelected){
                        mPVData.existingBarCode = if (position == 0){"Yes"}else{"No"}
                        updateData()
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                    idExistingBarCodeSpinnerSelected = false
                }

            }

        binding.imgAi.setOnClickListener {
            if (binding.descriptionedt.text.toString().isNotEmpty()) {
                val query = binding.descriptionedt.text.toString().trim()
                hitAiSearchApi(query)
            }else{
                Toast.makeText(this@VerificationDetailsMobileActivity, "Field Cannot be Empty.", Toast.LENGTH_SHORT).show()
            }
        }

    }

    override fun onDestroy() {
        super.onDestroy()
        EventBus.getDefault().unregister(this)
        if (isRecording) {
            stopRecording()
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onNetworkChangeEvent(event: String) {
        if (event=="true") {
            binding.selectIv.setImageResource(R.drawable.select_icon)
            Toast.makeText(this,"You are online!",Toast.LENGTH_SHORT).show()
        } else {
            binding.selectIv.setImageResource(R.drawable.non_select_icon)
            Toast.makeText(this,"You are offline!",Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateData() {
        binding.descriptionedt.setText(mPVData.materialDesc ?: "")
        binding.idRemark.setText(mPVData.cRemarks ?: "")
        binding.uniqueid.text = "Asset ID: " + mPVData.itemcode


        if(mPVData.availabilityofAsset.isNullOrEmpty()){
            mPVData.availabilityofAsset = "Yes"
        }

        if(mPVData.existingBarCode.isNullOrEmpty()){
            mPVData.existingBarCode = "Yes"
        }


        if (mPVData.assCondition.isNullOrEmpty()){
            mPVData.assCondition =  "Working"
        }


        binding.idAssetAvailability.text = mPVData.availabilityofAsset
        binding.idCurrentLocation.setText(mPVData.presentLocation)
        binding.idExistingBarCode.text = mPVData.existingBarCode
        binding.idBarCodeNumber.setText(mPVData.barcodeNumber)
        binding.idNoOfContract.setText(mPVData.noOfContract)
        binding.idNoOfAssetmaximo.setText(mPVData.nosOfAsestMaximo)
        binding.idRemarkNew.text = mPVData.remarks
        binding.idMaximoAssetInfo.setText(mPVData.maximoAssetInfo)
        binding.idOwnedBy.setText(mPVData.mOwnedBy)
        binding.idOperatedBy.setText(mPVData.mOperatedBy)
        binding.idMaintainedBy.setText(mPVData.mMaintainer)
        binding.idNouneModifierRemark.setText(mPVData.mReworkRemarks)

        binding.oldTagId.text = mPVData.oldTagNo
        binding.newTagId.text = mPVData.newTagNo

        binding.idEquipName.setText(mPVData.equipment!!.name)
        binding.idEquipModelNo.setText(mPVData.equipment!!.modelno)
        binding.idEquipManufacture.setText(mPVData.equipment!!.manufacturer)
        binding.idEquipTagNo.setText(mPVData.equipment!!.tagno)
        binding.idSerialNo.setText(mPVData.equipment!!.serialno)
        binding.idEquipAdditionalInfo.setText(mPVData.equipment!!.additionalinfo)

//        if (mPVData.isNewOne == true) {
//            binding.descriptionedt.isFocusable = true
//        } else {
//            binding.descriptionedt.isFocusable = false
//
//        }

        val assetMinorClass1 =
            data?.minorClasses?.filter { s -> (s.id.equals(mPVData.minorClass)) }

        if (!assetMinorClass1.isNullOrEmpty()) {
            binding.functiontextView.text = assetMinorClass1[0].minorClass
        }

        val tempAssetEqui =
            data?.equipmentClasses?.filter { s -> (s.id.equals(mPVData.equipmentClass)) }

        if (!tempAssetEqui.isNullOrEmpty()) {
            binding.equipmenttv.text = tempAssetEqui[0].equipmentClass
        }

        val assetRegion1 =
            data?.regions?.filter { s -> (s.id.equals(mPVData.region)) }

        if (!assetRegion1.isNullOrEmpty()) {
            binding.textView.text = assetRegion1[0].region
        }

        val assetArea1 =
            data?.areas?.filter { s -> (s.id.equals(mPVData.area)) }

        if (!assetArea1.isNullOrEmpty()) {
            binding.areatextView.text = assetArea1[0].area
        }

        val assetSubArea1 =
            data?.subAreas?.filter { s -> (s.id.equals(mPVData.subArea)) }

        if (!assetSubArea1.isNullOrEmpty()) {
            binding.subareatextView.text = assetSubArea1[0].subArea
        }

        val assetSubSystemIdentifier1 =
            data?.identifiers?.filter { s -> (s.id.equals(mPVData.identifier)) }

        if (!assetSubSystemIdentifier1.isNullOrEmpty()) {
            binding.subsystemtextView.text = assetSubSystemIdentifier1[0].identifier
        }

        val assetEquipmentType1 =
            data?.equipmentTypes?.filter { s -> (s.id.equals(mPVData.equipmentType)) }

        if (!assetEquipmentType1.isNullOrEmpty()) {
            binding.Equipment.text = assetEquipmentType1[0].equipmentType
        }

        if (data?.locations.isNullOrEmpty()) {
            val flocCode1 =
                data?.locations?.filter { s -> (s.id.equals(mPVData.function)) }

            if (!flocCode1.isNullOrEmpty()) {
                binding.locationtv.text = flocCode1[0].location
            }
        }


        val assetCity1 =
            data?.cities?.filter { s -> (s.id.equals(mPVData.city)) }

        if (!assetCity1.isNullOrEmpty()) {
            binding.citytextView.text = assetCity1[0].city
        }

        if (mPVData.assetCondition?.corrosion.equals("High")) {
            observableCorrosion.set('h')
        } else if (mPVData.assetCondition?.corrosion.equals("Medium")) {
            observableCorrosion.set('m')
        } else {
            observableCorrosion.set('n')
        }

        if (mPVData.assetCondition?.damage.equals("High")) {
            observableDamage.set('h')
        } else if (mPVData.assetCondition?.damage.equals("Medium")) {
            observableDamage.set('m')
        } else {
            observableDamage.set('n')
        }

        if (mPVData.assetCondition?.leakage.equals("High")) {
            observableLeakage.set('h')
        } else if (mPVData.assetCondition?.leakage.equals("Medium")) {
            observableLeakage.set('m')
        } else {
            observableLeakage.set('n')
        }


        if (mPVData.assetCondition?.vibration.equals("High")) {
            observableVibration.set('h')
        } else if (mPVData.assetCondition?.vibration.equals("Medium")) {
            observableVibration.set('m')
        } else {
            observableVibration.set('n')
        }

        if (mPVData.assetCondition?.temparature.equals("High")) {
            observableTemperature.set('h')
        } else if (mPVData.assetCondition?.temparature.equals("Medium")) {
            observableTemperature.set('m')
        } else {
            observableTemperature.set('n')
        }

        if (mPVData.assetCondition?.smell.equals("High")) {
            observableSmell.set('h')
        } else if (mPVData.assetCondition?.smell.equals("Medium")) {
            observableSmell.set('m')
        } else {
            observableSmell.set('n')
        }

        if (mPVData.assetCondition?.noise.equals("High")) {
            observableNoise.set('h')
        } else if (mPVData.assetCondition?.noise.equals("Medium")) {
            observableNoise.set('m')
        } else {
            observableNoise.set('n')
        }

        if (mPVData.idleOperational?.equals("Idle") == true) {
            mFunctional.set('n')
        } else {
            mFunctional.set('f')
        }


        binding.latitudeValue.setText(mPVData.gIS?.lattitudeStart)
        binding.longitudeValue.setText(mPVData.gIS?.longitudeStart)

        binding.remark.setText(mPVData.assetConditionRemarks)
        binding.idModelNo.setText(mPVData.modelNo)
        binding.idNoune.text = mPVData.noun
        binding.idModifier.text = mPVData.modifier



        binding.latitudeValue.addTextChangedListener(MyTextWatcher("lat1"))
        binding.longitudeValue.addTextChangedListener(MyTextWatcher("lan1"))
        binding.descriptionedt.addTextChangedListener(MyTextWatcher("descriptionedt"))
        binding.idRemark.addTextChangedListener(MyTextWatcher("idRemark"))
        binding.remark.addTextChangedListener(MyTextWatcher("remark"))
        binding.idManufacturerName.addTextChangedListener(MyTextWatcher("idManufacturerName"))
        binding.idParthNo.addTextChangedListener(MyTextWatcher("idParthNo"))
        binding.idModelNo.addTextChangedListener(MyTextWatcher("idModelNo"))
        binding.idAssetAvailability.addTextChangedListener(MyTextWatcher("idAssetAvailability"))
        binding.idCurrentLocation.addTextChangedListener(MyTextWatcher("idCurrentLocation"))
        binding.idExistingBarCode.addTextChangedListener(MyTextWatcher("idExistingBarCode"))
        binding.idBarCodeNumber.addTextChangedListener(MyTextWatcher("idBarCodeNumber"))
        binding.idNoOfContract.addTextChangedListener(MyTextWatcher("idNoOfContract"))
        binding.idNoOfAssetmaximo.addTextChangedListener(MyTextWatcher("idNoOfAssetmaximo"))
        binding.idRemarkNew.addTextChangedListener(MyTextWatcher("idRemarkNew"))
        binding.idMaximoAssetInfo.addTextChangedListener(MyTextWatcher("idMaximoAssetInfo"))
        binding.idOwnedBy.addTextChangedListener(MyTextWatcher("idOwnedBy"))
        binding.idOperatedBy.addTextChangedListener(MyTextWatcher("idOperatedBy"))
        binding.idMaintainedBy.addTextChangedListener(MyTextWatcher("idMaintainedBy"))
        binding.idNouneModifierRemark.addTextChangedListener(MyTextWatcher("idNouneModifierRemark"))
        binding.idEquipName.addTextChangedListener(MyTextWatcher("idEquipName"))
        binding.idEquipModelNo.addTextChangedListener(MyTextWatcher("idEquipModelNo"))
        binding.idEquipManufacture.addTextChangedListener(MyTextWatcher("idEquipManufacture"))
        binding.idEquipTagNo.addTextChangedListener(MyTextWatcher("idEquipTagNo"))
        binding.idSerialNo.addTextChangedListener(MyTextWatcher("idSerialNo"))
        binding.idEquipAdditionalInfo.addTextChangedListener(MyTextWatcher("idEquipAdditionalInfo"))


        mPVData.assetImages.namePlateText!!.forEach {
            if(mPVData.assetImages.namePlateImge!!.isNotEmpty()){
                if (binding.namePlateOneTvValue.text.toString().isEmpty()) {
                    binding.namePlateOneTvValue.text = it
                } else {
                    binding.namePlateOneTvValue.text =
                        binding.namePlateOneTvValue.text.toString() + "\n" + it
                }
            }else{
                binding.namePlateOneTvValue.text = ""
            }
        }

        mPVData.assetImages.namePlateTextTwo!!.forEach {
            if(mPVData.assetImages.namePlateImgeTwo.isNotEmpty()){
                if (binding.namePlateTwoTvValue.text.toString().isEmpty()) {
                    binding.namePlateTwoTvValue.text =it
                } else {
                    binding.namePlateTwoTvValue.text =
                        binding.namePlateTwoTvValue.text.toString() + "\n" + it
                }
            }else{
                binding.namePlateTwoTvValue.text =""
            }

        }
//        getNounViewModel.getAttributes(mPVData.noun ?: "", mPVData.modifier ?: "")

    }

    val numberArray: ArrayList<NumberData> = ArrayList()
    var adapter: NumberAdapter? = null

    private fun initRecyclerView() {

        numberArray.clear()

        var itrater: Int = 0

        mPVData.bomModel!!.forEach {
            val data = NumberData()
            data.number = (itrater + 1).toString()

            numberArray.add(data)
            itrater += 1
        }

        if (!numberArray.isNullOrEmpty()) {
            numberArray[numberArray.size - 1].let {
                it.isSelected = true
            }

            val horizontalLayoutManagaer =
                LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
            horizontalLayoutManagaer.reverseLayout = true
            binding.rcyPagerCount.layoutManager = horizontalLayoutManagaer
            adapter = NumberAdapter(numberArray, this, this)
            binding.rcyPagerCount.adapter = adapter
        }

        updateRecyclerView()
    }


    private fun setViewClick() {
        binding.imageViewAudioPvRemark.setOnClickListener {startSpeechRecognition(binding.idRemark)  }
        binding.imageViewAudio.setOnClickListener {startSpeechRecognition(binding.remark)  }
        binding.imageViewAudioReworkRm.setOnClickListener {startSpeechRecognition(binding.idNouneModifierRemark)  }




        binding.audioNoiseIv.setOnClickListener {
            ActivityCompat.requestPermissions(this, permissions, REQUEST_RECORD_AUDIO_PERMISSION)
            if (isRecording) {
                stopRecording()
                binding.audioNoiseIv.setImageResource(R.drawable.record_ic_new)  // Change to initial icon
            } else {
                startRecording()
                binding.audioNoiseIv.setImageResource(R.drawable.pause_audio)  // Change icon to indicate recording
            }
            isRecording = !isRecording
        }

        binding.idClear.setOnClickListener {
            binding.oldTagId.text = ""
            mPVData.oldTagNo = ""
        }


        binding.idClearNewTag.setOnClickListener {

            binding.newTagId.text = ""
            mPVData.newTagNo = ""

        }


        binding.locationClear.setOnClickListener {
            binding.longitudeValue.setText("")
            binding.latitudeValue.setText("")
        }



        val commonTouchListener = View.OnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
                v.parent.requestDisallowInterceptTouchEvent(true)
            }
            v.onTouchEvent(event)
        }

        binding.idRemark.setOnTouchListener(commonTouchListener)
        binding.remark.setOnTouchListener(commonTouchListener)
        binding.idNouneModifierRemark.setOnTouchListener(commonTouchListener)
        binding.idRemarkNew.setOnTouchListener(commonTouchListener)


        binding.itemClick.setOnClickListener {
            val bomModel = BOMModel()
            bomModel.uniqueId = System.currentTimeMillis().toString()
            bomModel.equipmentId = mPVData.uniqueId
            mPVData.bomModel!!.add(bomModel)
            initRecyclerView()
            bomPageAdapter.updateAdapter(mPVData.bomModel!!.size)
            binding.viewPager.currentItem = mPVData.bomModel!!.size - 1
        }

        binding.namePlateOneTvValue.setOnClickListener {
            val intent = Intent(this, DisplayActivity::class.java)
            intent.putStringArrayListExtra("EXTRACTED_TEXT", ArrayList(mPVData.assetImages.namePlateText!!))
            startActivity(intent)
        }

        binding.namePlateTwoTvValue.setOnClickListener {
            val intent = Intent(this, DisplayActivity::class.java)
            intent.putStringArrayListExtra("EXTRACTED_TEXT", ArrayList(mPVData.assetImages.namePlateTextTwo!!))
            startActivity(intent)
        }


        binding.newTagScanner.setOnClickListener {
            TedPermission.create()
                .setPermissionListener(object : PermissionListener {
                    override fun onPermissionGranted() {
                        ScannerActivity.start(context, object : actionSelected {
                            override fun optionChosen(action: String, from: String) {
                                binding.newTagId.text = action
                                mPVData.newTagNo = action
                            }

                        })
                    }

                    override fun onPermissionDenied(deniedPermissions: List<String>) {}
                })
                .setDeniedMessage("If you reject permission,you can not use this service\n\nPlease turn on permissions at [Setting] > [Permission]")
                .setPermissions(
                    Manifest.permission.CAMERA
                )
                .check()

        }


        binding.scanImage.setOnClickListener {
            TedPermission.create()
                .setPermissionListener(object : PermissionListener {
                    override fun onPermissionGranted() {
                        ScannerActivity.start(context, object : actionSelected {
                            override fun optionChosen(action: String, from: String) {
                                binding.oldTagId.text = action
                                mPVData.oldTagNo = action
                            }

                        })
                    }

                    override fun onPermissionDenied(deniedPermissions: List<String>) {}
                })
                .setDeniedMessage("If you reject permission,you can not use this service\n\nPlease turn on permissions at [Setting] > [Permission]")
                .setPermissions(
                    Manifest.permission.CAMERA)
                .check()

        }

        binding.btnSave.setOnClickListener {
            saveDataToLocal()
        }
        binding.imgBack.setOnClickListener {
            onBackPressed()
        }

        binding.firstDropDown.setOnClickListener {
            if (dropDownVisibility.get() != '1') {
                dropDownVisibility.set('1')
            } else {
                dropDownVisibility.set('0')
            }

        }

        binding.secondDropDown.setOnClickListener {
            if (dropDownVisibility.get() != '2') {
                dropDownVisibility.set('2')
            } else {
                dropDownVisibility.set('0')
            }

        }

        binding.thirdDropDown.setOnClickListener {
            if (dropDownVisibility.get() != '3') {
                dropDownVisibility.set('3')
            } else {
                dropDownVisibility.set('0')
            }
        }

        binding.fourthDropDown.setOnClickListener {
            if (dropDownVisibility.get() != '4') {
                dropDownVisibility.set('4')
            } else {
                dropDownVisibility.set('0')
            }
        }

        binding.fifthDropDown.setOnClickListener {
            if (dropDownVisibility.get() != '5') {
                dropDownVisibility.set('5')
            } else {
                dropDownVisibility.set('0')
            }
        }


        binding.equipmentDropDown.setOnClickListener {
            if (dropDownVisibility.get() != '7') {
                dropDownVisibility.set('7')
            } else {
                dropDownVisibility.set('0')
            }
        }

        binding.nownModifierDropDown.setOnClickListener {
            if (dropDownVisibility.get() != '8') {
                dropDownVisibility.set('8')
            } else {
                dropDownVisibility.set('0')
            }
        }

        binding.additionalTab.setOnClickListener {
            if (dropDownVisibility.get() != '6') {
                dropDownVisibility.set('6')
            } else {
                dropDownVisibility.set('0')
            }
        }

        binding.thirdDropDownNew.setOnClickListener {
            if (dropDownVisibility.get() != '9') {
                dropDownVisibility.set('9')
            } else {
                dropDownVisibility.set('0')
            }
        }


        binding.locationIcon.setOnClickListener {
            if (currentLocation != null) {
                binding.latitudeValue.setText(LocationConverter.getLongitudeAsDMS(currentLocation, 3))
                binding.longitudeValue.setText(LocationConverter.getLatitudeAsDMS(currentLocation, 3))
            } else {
                val location = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                location?.let {
                    binding.latitudeValue.setText(LocationConverter.getLatitudeAsDMS(it, 3))
                    binding.longitudeValue.setText( LocationConverter.getLongitudeAsDMS(it, 3))
                }
            }
        }


        binding.idNoune.setOnClickListener {
            val tempList: List<AttributesItem> =
                mPVData.characteristics!!.filter { s -> s.definition != null }
            if (tempList.isNotEmpty()) {
                CommonUtils.showAlertWithCancel(
                    this,
                    "Do you want to clear the list ?",
                    object : CommonInterface {
                        override fun btnPositiveSelected(dialog: DialogInterface) {
                            dialog.dismiss()
                            showBottomSheet()
                        }

                        override fun btnNegativeSelected(dialog: DialogInterface) {
                            dialog.dismiss()
                        }
                    })
            } else {
                showBottomSheet()
            }

        }



        binding.idModifier.setOnClickListener {
            if (mPVData.noun.isNullOrEmpty()) {
                Toast.makeText(this, "Please select noun", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            getNounViewModel.getModifier(mPVData.noun ?: "").let {
                val tempList: ArrayList<AttributesItem> = ArrayList()
                it.let { it ->
                    it.forEach {
                        val test = tempList.filter { s -> (s.modifier.equals(it.modifier)) }
                        if (test.isEmpty()) {
                            tempList.add(it)
                        }
                    }

                }

                var modalBottomSheet: ChooseModifierBottomsheet? = null
                modalBottomSheet = ChooseModifierBottomsheet("Modifier", tempList, object :
                    ItemSelectedForNoune {
                    override fun selectedItem(noun: String) {
                        mPVData.modifier = noun
                        binding.idModifier.setText(noun)
                        modalBottomSheet?.dismiss()
                        getNounViewModel.getAttributes(mPVData.noun ?: "", mPVData.modifier ?: "")
                    }
                })

                modalBottomSheet.show(
                    supportFragmentManager,
                    FunctionalLocationChooseBottomsheet.TAG
                )
            }
        }


    }



    private fun showBottomSheet() {
        nounList.let {
            var modalBottomSheet: ChooseNounBottomsheet? = null
            modalBottomSheet = ChooseNounBottomsheet("Noun", it, object : ItemSelectedForNoune {
                override fun selectedItem(noun: String) {
                    mPVData.noun = noun
                    mPVData.modifier = ""
                    mPVData.characteristics!!.clear()
                    updateData()
                    modalBottomSheet?.dismiss()
                }
            })

            modalBottomSheet.show(
                supportFragmentManager,
                FunctionalLocationChooseBottomsheet.TAG
            )
        }

    }

    @SuppressLint("SuspiciousIndentation")
    private fun saveDataToLocal() {
            CommonUtils.showAlertWithCancel(this, "Item Saved successfully in local database",
                object : CommonInterface {
                    @RequiresApi(Build.VERSION_CODES.O)
                    override fun btnPositiveSelected(dialog: DialogInterface) {
                        val gson = Gson()
                        val myType = object : TypeToken<UserDetailsResponse>() {}.type
                        val userDetailsResponse = gson.fromJson<UserDetailsResponse>(
                            iStockApplication.appPreference!!.KEY_USER_DETAILS, myType)

                        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ")
                        val currentDate = sdf.format(Date())
                        println(" C DATE is  $currentDate")

                        mPVData.isSaved = true
                        mPVData.mVerificateionDate = currentDate
                        mPVData.mVerifiedBy = userDetailsResponse.userid

                        var i = 0
                        var id = -1
                        for (x in iStockApplication.pvDataModel.data) {

                            if (x.itemcode.equals(mPVData.itemcode)) {
                                id = i
                                break
                            }

                            i += 1
                        }

                        if (id != -1) {
                            iStockApplication.pvDataModel.data.removeAt(id)
                        }
                        iStockApplication.saveData(iStockApplication.pvDataModel.data)
                        iStockApplication.saveCompletedItem(mPVData)
                        createExcelSheetEquipment(mPVData)
                        isneedtoSave = false
                        dialog.dismiss()
                        finish()
                    }

                    override fun btnNegativeSelected(dialog: DialogInterface) {
                        dialog.dismiss()
                    }
                })

    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun createExcelSheetEquipment(vararg mPVData: PVData) {
        try {
            val today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
            val fileName = "Istock_Equipment_${today}.xls"
            val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val internalDir = File(downloadDir, "IstockExcelFiles/$today")

            if (!internalDir.exists()) {
                val created = internalDir.mkdirs()
                if (!created) {
                    Log.e("ExcelSheet", "Failed to create directory: ${internalDir.absolutePath}")
                    return
                }
            }

            val file = File(internalDir, fileName)
            val workbook: WritableWorkbook
            val sheet: WritableSheet

            // Check if the file exists; create or update as needed
            if (file.exists()) {
                workbook = Workbook.createWorkbook(file, Workbook.getWorkbook(file))
                sheet = workbook.getSheet(0)
            } else {
                workbook = Workbook.createWorkbook(file)
                sheet = workbook.createSheet("Material Sheet", 0)

                val headerFont = WritableFont(WritableFont.ARIAL, 10, WritableFont.BOLD)
                val headerFormat = WritableCellFormat(headerFont).apply { setBackground(Colour.GRAY_25) }
                for ((index, header) in headers.withIndex()) {
                    sheet.addCell(Label(index, 0, header, headerFormat))
                }
            }

            val dataFont = WritableFont(WritableFont.ARIAL, 10)
            val dataFormat = WritableCellFormat(dataFont)

            // Add data rows
            for (data in mPVData) {
                var row = -1

                for (rowIndex in 1 until sheet.rows) {
                    val cell: WritableCell = sheet.getWritableCell(0, rowIndex)
                    if (cell.contents == data.itemcode) {
                        row = rowIndex
                        break
                    }
                }

                // If no matching row is found, add a new row
                if (row == -1) {
                    row = sheet.rows
                }



                if (data.characteristics!!.isNotEmpty()) {
                    for (data1 in data.characteristics) {
                        sheet.addCell(Label(0, row, data.equipmentDesc, dataFormat))
                        sheet.addCell(Label(1, row, data.assetNo, dataFormat))
                        sheet.addCell(Label(2, row, data.noun, dataFormat))
                        sheet.addCell(Label(3, row, data.modifier, dataFormat))
                        sheet.addCell(Label(4, row, data1.characteristic, dataFormat))
                        sheet.addCell(Label(5, row, data1.definition, dataFormat))
                        sheet.addCell(Label(6, row, data1.newValues, dataFormat))
                        sheet.addCell(Label(7, row, data.assetImages.assetImage.toString(), dataFormat))
                        sheet.addCell(Label(8, row, data.assetImages.namePlateImge.toString(), dataFormat))
                        val step1 = data.assetImages.namePlateText.toString().replace("\n", " ")
                        val normalText = step1.replace(Regex("\\(.*?\\)|F[0-9]+|Caps Lock|Shift|Ctrd|Fn|\\["), "")
                        sheet.addCell(Label(9, row,normalText, dataFormat))
                        sheet.addCell(Label(10, row, data.assetImages.namePlateImgeTwo.toString(), dataFormat))
                        val step2 = data.assetImages.namePlateTextTwo.toString().replace("\n", " ")
                        val normalText2 = step2.replace(Regex("\\(.*?\\)|F[0-9]+|Caps Lock|Shift|Ctrd|Fn|\\["), "")
                        sheet.addCell(Label(11, row, normalText2, dataFormat))
                        sheet.addCell(Label(12, row, data.remarks, dataFormat))
                        sheet.addCell(Label(13, row, data.mReworkRemarks, dataFormat))
                        sheet.addCell(Label(14, row, data.gIS!!.longitudeStart, dataFormat))
                        sheet.addCell(Label(15, row, data.gIS!!.lattitudeStart, dataFormat))
                        sheet.addCell(Label(16, row, data.assetImages.oldTagImage.toString(), dataFormat))
                        sheet.addCell(Label(17, row, data.oldTagNo, dataFormat))
                        sheet.addCell(Label(18, row, data.assetImages.newTagImage.toString(), dataFormat))
                        sheet.addCell(Label(19, row, data .newTagNo, dataFormat))
                        sheet.addCell(Label(20, row, data.equipment!!.name, dataFormat))
                        sheet.addCell(Label(21, row, data.equipment!!.modelno, dataFormat))
                        sheet.addCell(Label(22, row, data.equipment!!.manufacturer, dataFormat))
                        sheet.addCell(Label(23, row, data.equipment!!.tagno, dataFormat))
                        sheet.addCell(Label(24, row, data.equipment!!.serialno, dataFormat))
                        sheet.addCell(Label(25, row, data.equipment!!.additionalinfo, dataFormat))
                        sheet.addCell(Label(26, row, data.assetCondition!!.corrosion, dataFormat))
                        sheet.addCell(Label(27, row, data.assetCondition!!.damage, dataFormat))
                        sheet.addCell(Label(28, row, data.assetCondition!!.leakage, dataFormat))
                        sheet.addCell(Label(29, row, data.assetCondition!!.vibration, dataFormat))
                        sheet.addCell(Label(30, row, data.assetCondition!!.temparature, dataFormat))
                        sheet.addCell(Label(31, row, data.assetCondition!!.smell, dataFormat))
                        sheet.addCell(Label(32, row, data.assetCondition!!.noise, dataFormat))
                        sheet.addCell(Label(33, row, data.assetConditionRemarks, dataFormat))
                        sheet.addCell(Label(34, row, data.assetCondition!!.corrosionImage.toString(), dataFormat))
                        sheet.addCell(Label(35, row, data.assetCondition!!.damageImage.toString(), dataFormat))
                        sheet.addCell(Label(36, row, data.assetCondition!!.leakageImage.toString(), dataFormat))
                        sheet.addCell(Label(37, row, data.assetCondition!!.temparatureImage.toString(), dataFormat))
                        row++
                    }
                }else{
                    sheet.addCell(Label(0, row, data.equipmentDesc, dataFormat))
                    sheet.addCell(Label(1, row, data.assetNo, dataFormat))
                    sheet.addCell(Label(2, row, data.noun, dataFormat))
                    sheet.addCell(Label(3, row, data.modifier, dataFormat))
                    sheet.addCell(Label(4, row, "", dataFormat))
                    sheet.addCell(Label(5, row, "", dataFormat))
                    sheet.addCell(Label(6, row, "", dataFormat))
                    sheet.addCell(Label(7, row, data.assetImages.assetImage.toString(), dataFormat))
                    sheet.addCell(Label(8, row, data.assetImages.namePlateImge.toString(), dataFormat))
                    val step1 = data.assetImages.namePlateText.toString().replace("\n", " ")
                    val normalText = step1.replace(Regex("\\(.*?\\)|F[0-9]+|Caps Lock|Shift|Ctrd|Fn|\\["), "")
                    sheet.addCell(Label(9, row,normalText, dataFormat))
                    sheet.addCell(Label(10, row, data.assetImages.namePlateImgeTwo.toString(), dataFormat))
                    val step2 = data.assetImages.namePlateTextTwo.toString().replace("\n", " ")
                    val normalText2 = step2.replace(Regex("\\(.*?\\)|F[0-9]+|Caps Lock|Shift|Ctrd|Fn|\\["), "")
                    sheet.addCell(Label(11, row, normalText2, dataFormat))
                    sheet.addCell(Label(12, row, data.remarks, dataFormat))
                    sheet.addCell(Label(13, row, data.mReworkRemarks, dataFormat))
                    sheet.addCell(Label(14, row, data.gIS!!.longitudeStart, dataFormat))
                    sheet.addCell(Label(15, row, data.gIS!!.lattitudeStart, dataFormat))
                    sheet.addCell(Label(16, row, data.assetImages.oldTagImage.toString(), dataFormat))
                    sheet.addCell(Label(17, row, data.oldTagNo, dataFormat))
                    sheet.addCell(Label(18, row, data.assetImages.newTagImage.toString(), dataFormat))
                    sheet.addCell(Label(19, row, data.newTagNo, dataFormat))
                    sheet.addCell(Label(20, row, data.equipment!!.name, dataFormat))
                    sheet.addCell(Label(21, row, data.equipment!!.manufacturer, dataFormat))
                    sheet.addCell(Label(22, row, data.equipment!!.modelno, dataFormat))
                    sheet.addCell(Label(23, row, data.equipment!!.tagno, dataFormat))
                    sheet.addCell(Label(24, row, data.equipment!!.serialno, dataFormat))
                    sheet.addCell(Label(25, row, data.equipment!!.additionalinfo, dataFormat))
                    sheet.addCell(Label(26, row, data.assetCondition!!.corrosion, dataFormat))
                    sheet.addCell(Label(27, row, data.assetCondition!!.damage, dataFormat))
                    sheet.addCell(Label(28, row, data.assetCondition!!.leakage, dataFormat))
                    sheet.addCell(Label(29, row, data.assetCondition!!.vibration, dataFormat))
                    sheet.addCell(Label(30, row, data.assetCondition!!.temparature, dataFormat))
                    sheet.addCell(Label(31, row, data.assetCondition!!.smell, dataFormat))
                    sheet.addCell(Label(32, row, data.assetCondition!!.noise, dataFormat))
                    sheet.addCell(Label(33, row, data.assetConditionRemarks, dataFormat))
                    sheet.addCell(Label(34, row, data.assetCondition!!.corrosionImage.toString(), dataFormat))
                    sheet.addCell(Label(35, row, data.assetCondition!!.damageImage.toString(), dataFormat))
                    sheet.addCell(Label(36, row, data.assetCondition!!.leakageImage.toString(), dataFormat))
                    sheet.addCell(Label(37, row, data.assetCondition!!.temparatureImage.toString(), dataFormat))
                    row++
                }
            }

            // Adjust column width
            for (col in headers.indices) {
                sheet.setColumnView(col, getPreferredColumnWidth(sheet, col))
            }

            // Save the workbook
            workbook.write()
            workbook.close()

//            Toast.makeText(this, "Excel file created: ${file.absolutePath}", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("ExcelSheet", "Error creating Excel sheet: ${e.message}")
        }
    }


    private fun getPreferredColumnWidth(sheet: jxl.Sheet, col: Int): Int {
        var maxWidth = 0
        val numRows = sheet.rows
        for (row in 0 until numRows) {
            val cell = sheet.getCell(col, row)
            val contentWidth = cell.contents.length * 256
            maxWidth = maxOf(maxWidth, contentWidth)
        }
        return (maxWidth / 256) + 1  // Convert back from units to characters and add a little extra padding
    }

    fun chooseGalleryOrCameraBottomSheet(open: String) {
        val bottomSheetFilterDialogFragment = CustomBottomSheetDialogFragment(open, this)
        bottomSheetFilterDialogFragment.show(supportFragmentManager, "bottomSheetFrag")
    }

    fun openBottomSheet(open: String) {

        VerificationDetailsActivity.mPVData = mPVData

        var modalBottomSheet: FunctionalLocationChooseBottomsheet? = null
        modalBottomSheet =
            data?.let {
                FunctionalLocationChooseBottomsheet(open, it, object :
                    FuntionalLocationFragment.itemSelected {
                    override fun selectedItem(id: String, code: String, name: String) {
                        modalBottomSheet?.dismiss()

                        when (open) {
                            assetRegion -> {
                                mPVData.region = id
                                binding.textView.setText(name)
                            }

                            assetCity -> {
                                mPVData.city = id
                                binding.citytextView.setText(name)
                            }

                            assetArea -> {
                                mPVData.area = id
                                binding.areatextView.setText(name)
                            }

                            assetSubArea -> {
                                mPVData.subArea = id
                                binding.subareatextView.setText(name)
                            }

                            assetMinorClass -> {
                                mPVData.minorClass = id
                                binding.functiontextView.setText(name)
                            }

                            assetSubSystemIdentifier -> {
                                mPVData.identifier = id
                                binding.subsystemtextView.setText(name)
                            }

                            flocCode -> {
                                binding.locationtv.setText(name)
                                mPVData.functionalLoc = id
                            }

                            assetEquipmentType -> {
                                mPVData.equipmentType = id
                                binding.Equipment.setText(name)
                            }

                            assetEquipmentClassFunctional -> {
                                mPVData.equipmentClass = id
                                binding.equipmenttv.setText(name)
                            }
                        }

                    }
                })
            }

        modalBottomSheet?.show(supportFragmentManager, FunctionalLocationChooseBottomsheet.TAG)
    }


    private fun requestLocation() {
        val hasGps = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val hasNetwork = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                LOCATION_PERMISSION_REQUEST_CODE
            )
            return
        }
        fusedLocationProviderClient =
            LocationServices.getFusedLocationProviderClient(this)

        fusedLocationProviderClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                currentLocation = location
            } else {
                if (hasGps) {
                    locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        5000,
                        0F,
                        locationListenerGPS
                    )
                }
                if (hasNetwork) {
                    locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        5000,
                        0F,
                        locationListenerGPS
                    )
                }
            }
        }
    }


    private var locationListenerGPS: LocationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            currentLocation = location
        }

        override fun onStatusChanged(provider: String, status: Int, extras: Bundle) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}


    }

    override fun onResume() {
        super.onResume()
        if(CommonUtils.isConnectedToInternet(this)){
            binding.selectIv.setImageResource(R.drawable.select_icon)
        }else{
            binding.selectIv.setImageResource(R.drawable.non_select_icon)
        }
        requestLocation()
    }

    private fun isLocationEnabled() {
        if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            val alertDialog: AlertDialog.Builder = AlertDialog.Builder(this)
            alertDialog.setTitle("Enable Location")
            alertDialog.setMessage("Your locations setting is not enabled. Please enabled it in settings menu.")
            alertDialog.setPositiveButton("Location Settings",
                DialogInterface.OnClickListener { dialog, which ->
                    val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                    startActivity(intent)
                })
            alertDialog.setNegativeButton("Cancel",
                DialogInterface.OnClickListener { dialog, which -> dialog.cancel() })
            val alert: AlertDialog = alertDialog.create()
            alert.show()
        } else {
//            val alertDialog: AlertDialog.Builder = AlertDialog.Builder(requireContext())
//            alertDialog.setTitle("Confirm Location")
//            alertDialog.setMessage("Your Location is enabled, please enjoy")
//            alertDialog.setNegativeButton("Back to interface",
//                DialogInterface.OnClickListener { dialog, which -> dialog.cancel() })
//            val alert: AlertDialog = alertDialog.create()
//            alert.show()
        }
    }

    override fun onPause() {
        super.onPause()
        locationManager.removeUpdates(locationListenerGPS)
    }


    override fun onBackPressed() {
        if (isneedtoSave) {
            iStockApplication.saveNonCompletedItem(mPVData)
        }
        super.onBackPressed()
    }

    class MyTextWatcher(val type: String) : TextWatcher {
        override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {

        }

        override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {

        }

        override fun afterTextChanged(p0: Editable?) {

            if (type.equals("lat1")) {
                mPVData.gIS?.lattitudeStart = p0.toString()
            }


            if (type.equals("lan1")) {
                mPVData.gIS?.longitudeStart = p0.toString()
            }


            if (type.equals("lat2")) {
                mPVData.gIS?.lattitudeEnd = p0.toString()
            }

            if (type.equals("lan2")) {
                mPVData.gIS?.longitudeEnd = p0.toString()
            }

            if (type.equals("descriptionedt")) {
                mPVData.equipmentDesc = p0.toString()
            }

            if (type.equals("idRemark")) {
                mPVData.cRemarks = p0.toString()
            }

            if (type.equals("remark")) {
                mPVData.assetConditionRemarks = p0.toString()
            }

            if (type.equals("idModelNo")) {
                mPVData.modelNo = p0.toString()
            }

            if (type.equals("idEquipName")) {
                mPVData.equipment!!.name = p0.toString()
            }

            if (type.equals("idSiteId")) {
                mPVData.siteId = p0.toString()
            }

            if (type.equals("idAssetNum")) {
                mPVData.pvassetNo = p0.toString()
            }

            if (type.equals("idDescriptionTar")) {
                mPVData.equipmentDesc = p0.toString()
            }
            if (type.equals("idMake")) {
                mPVData.manufacture = p0.toString()
            }

            if (type.equals("idParent")) {
                mPVData.parent = p0.toString()
            }
            if (type.equals("idLocation")) {
                mPVData.location = p0.toString()
            }

            if (type.equals("IdAssetType")) {
                mPVData.assetType = p0.toString()
            }

            if (type.equals("IdReportGroup")) {
                mPVData.reportGroup = p0.toString()
            }

            if (type.equals("IdSerialNum")) {
                mPVData.serialNo = p0.toString()
            }

            if (type.equals("idModelNum")) {
                mPVData.modelNo = p0.toString()
            }

            if (type.equals("idModelYear")) {
                mPVData.modelYear = p0.toString()
            }

//            if (type.equals("IdAsscond")) {
//                mPVData.assCondition = p0.toString()
//            }

            if (type.equals("idAssetAvailability")) {
                mPVData.availabilityofAsset = p0.toString()
            }

            if (type.equals("idExistingBarCode")) {
                mPVData.existingBarCode = p0.toString()
            }
            if (type.equals("idNoOfAssetmaximo")) {
                mPVData.nosOfAsestMaximo = p0.toString()
            }
            if (type.equals("idMaximoAssetInfo")) {
                mPVData.maximoAssetInfo = p0.toString()
            }

            if (type.equals("idMaintainedBy")) {
                mPVData.mMaintainer = p0.toString()
            }

            if (type.equals("idNouneModifierRemark")) {
                mPVData.mReworkRemarks = p0.toString()
            }
            if (type.equals("idOperatedBy")) {
                mPVData.mOperatedBy = p0.toString()
            }

            if (type.equals("idOwnedBy")) {
                mPVData.mOwnedBy = p0.toString()
            }

            if (type.equals("idRemarkNew")) {
                mPVData.remarks = p0.toString()
            }

            if (type.equals("idNoOfContract")) {
                mPVData.noOfContract = p0.toString()
            }

            if (type.equals("idBarCodeNumber")) {
                mPVData.barcodeNumber = p0.toString()
            }

            if (type.equals("idCurrentLocation")) {
                mPVData.presentLocation = p0.toString()
            }

            if (type.equals("idEquipModelNo")) {
                mPVData.equipment!!.modelno = p0.toString()
            }
            if (type.equals("idEquipManufacture")) {
                mPVData.equipment!!.manufacturer = p0.toString()
            }

            if (type.equals("idEquipTagNo")) {
                mPVData.equipment!!.tagno = p0.toString()
            }

            if (type.equals("idSerialNo")) {
                mPVData.equipment!!.serialno = p0.toString()
            }

            if (type.equals("idEquipAdditionalInfo")) {
                mPVData.equipment!!.additionalinfo = p0.toString()
            }

        }

    }

    fun functionalClick(condition: Char) {
        when (condition) {
            'f' -> {
                mFunctional.set('f')
            }

            'n' -> {
                mFunctional.set('n')
            }

            's' -> {
                mFunctional.set('s')
            }
        }

        setData()
    }

    fun assetConditionClick(condition: String) {

        when (condition) {
            "ch" -> {
                observableCorrosion.set('h')
            }

            "cm" -> {
                observableCorrosion.set('m')
            }

            "cn" -> {
                observableCorrosion.set('n')
            }

            "dh" -> {
                observableDamage.set('h')
            }

            "dm" -> {
                observableDamage.set('m')
            }

            "dn" -> {
                observableDamage.set('n')
            }

            "lh" -> {
                observableLeakage.set('h')
            }

            "lm" -> {
                observableLeakage.set('m')
            }

            "ln" -> {
                observableLeakage.set('n')
            }

            "vh" -> {
                observableVibration.set('h')
            }

            "vm" -> {
                observableVibration.set('m')
            }

            "vn" -> {
                observableVibration.set('n')
            }

            "th" -> {
                observableTemperature.set('h')
            }

            "tm" -> {
                observableTemperature.set('m')
            }

            "tn" -> {
                observableTemperature.set('n')
            }

            "sh" -> {
                observableSmell.set('h')
            }

            "sm" -> {
                observableSmell.set('m')
            }

            "sn" -> {
                observableSmell.set('n')
            }

            "nh" -> {
                observableNoise.set('h')
            }

            "nm" -> {
                observableNoise.set('m')
            }

            "nn" -> {
                observableNoise.set('n')
            }

        }

        calculateRank()
    }

    private fun setData() {
        if (observableCorrosion.get().equals('h')) {
            mPVData.assetCondition?.corrosion = "High"
        } else if (observableCorrosion.get().equals('m')) {
            mPVData.assetCondition?.corrosion = "Medium"
        } else {
            mPVData.assetCondition?.corrosion = "No"
        }

        if (observableLeakage.get().equals('h')) {
            mPVData.assetCondition?.leakage = "High"
        } else if (observableLeakage.get().equals('m')) {
            mPVData.assetCondition?.leakage = "Medium"
        } else {
            mPVData.assetCondition?.leakage = "No"
        }


        if (observableDamage.get().equals('h')) {
            mPVData.assetCondition?.damage = "High"
        } else if (observableDamage.get().equals('m')) {
            mPVData.assetCondition?.damage = "Medium"
        } else {
            mPVData.assetCondition?.damage = "No"
        }

        if (observableNoise.get().equals('h')) {
            mPVData.assetCondition?.noise = "High"
        } else if (observableNoise.get().equals('m')) {
            mPVData.assetCondition?.noise = "Medium"
        } else {
            mPVData.assetCondition?.noise = "No"
        }


        if (observableVibration.get().equals('h')) {
            mPVData.assetCondition?.vibration = "High"
        } else if (observableVibration.get().equals('m')) {
            mPVData.assetCondition?.vibration = "Medium"
        } else {
            mPVData.assetCondition?.vibration = "No"
        }

        if (observableSmell.get().equals('h')) {
            mPVData.assetCondition!!.smell = "High"
        } else if (observableSmell.get().equals('m')) {
            mPVData.assetCondition!!.smell = "Medium"
        } else {
            mPVData.assetCondition!!.smell = "No"
        }

        if (observableTemperature.get().equals('h')) {
            mPVData.assetCondition!!.temparature = "High"
        } else if (observableTemperature.get().equals('m')) {
            mPVData.assetCondition!!.temparature = "Medium"
        } else {
            mPVData.assetCondition!!.temparature = "No"
        }

        if (mFunctional.get().equals('f')) {
            mPVData.idleOperational = "Operational"
        } else if (mFunctional.get().equals('n')) {
            mPVData.idleOperational = "Idle"
        }
    }


    private fun calculateRank() {
        if (observableCorrosion.get().equals('h') || observableDamage.get().equals('h')
            || observableLeakage.get().equals('h') || observableVibration.get()
                .equals('h') || observableTemperature.get().equals('h')
            || observableSmell.get().equals('h') || observableSmell.get().equals('h')
        ) {

            mPVData.assetCondition!!.rank = "5"
            setData()
            return
        }

        if (observableCorrosion.get().equals('n') && observableDamage.get().equals('n')
            && observableLeakage.get().equals('n') && observableVibration.get().equals('n')
            && observableTemperature.get().equals('n') && observableSmell.get().equals('n')
            && observableSmell.get().equals('n')
        ) {
            mPVData.assetCondition!!.rank = "1"
            setData()
            return
        }

        var i = 0

        if (observableCorrosion.get().equals('m')) {
            i += 1
        }

        if (observableDamage.get().equals('m')) {
            i += 1
        }

        if (observableLeakage.get().equals('m')) {
            i += 1
        }
        if (observableVibration.get().equals('m')) {
            i += 1
        }

        if (observableTemperature.get().equals('m')) {
            i += 1
        }
        if (observableSmell.get().equals('m')) {
            i += 1
        }
        if (observableSmell.get().equals('m')) {
            i += 1
        }

        if (i == 1) {
            mPVData.assetCondition!!.rank = "2"
        } else if (i in 2..3) {
            mPVData.assetCondition!!.rank = "3"
        } else if (i > 3) {
            mPVData.assetCondition!!.rank = "4"
        }

        setData()
    }


    private fun openGallery() {
        val intent = Intent("android.intent.action.GET_CONTENT")
        intent.type = "image/*"

        activityLauncher.launch(intent)
    }




    private fun capturePhoto() {
        val tsLong = System.currentTimeMillis() / 1000
        val ts = tsLong.toString()

        capturedImage = File(
            getExternalFilesDir(Environment.DIRECTORY_PICTURES),
            "iStock_$ts.jpg"
        )
        if (capturedImage!!.exists()) {
            capturedImage!!.delete()
        }
        capturedImage!!.createNewFile()
        uri = if (Build.VERSION.SDK_INT >= 24) {
            FileProvider.getUriForFile(this, BuildConfig.APPLICATION_ID + ".provider", capturedImage!!)
        } else {
            Uri.fromFile(capturedImage)
        }
        imageDeta.uri = uri
        val intent = Intent("android.media.action.IMAGE_CAPTURE")
        intent.putExtra(MediaStore.EXTRA_OUTPUT, uri)
        activityLauncher.launch(intent)
    }

    override fun optionChosen(action: String, from: String) {
        mCameraOrGallery = action
        mAction = from
        if (action == CAMERATEXT) {
            TedPermission.create()
                .setPermissionListener(object : PermissionListener {
                    override fun onPermissionGranted() {
                        capturePhoto()
                    }

                    override fun onPermissionDenied(deniedPermissions: List<String>) {}
                })
                .setDeniedMessage("If you reject permission,you can not use this service\n\nPlease turn on permissions at [Setting] > [Permission]")
                .setPermissions(
                    Manifest.permission.CAMERA
                )
                .check()
        }

        if (action == GALLERYTEXT) {
            TedPermission.create()
                .setPermissionListener(object : PermissionListener {
                    override fun onPermissionGranted() {
                        openGallery()
                    }

                    override fun onPermissionDenied(deniedPermissions: List<String>) {}
                })
                .setDeniedMessage("If you reject permission, you cannot use this feature.\n\nPlease enable permissions in [Settings] > [Permissions].")
                .setPermissions(*getRequiredStoragePermissions()) // Handle API level differences
                .check()
        }


    }

    private fun getRequiredStoragePermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { // Android 13+
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES, // For reading images
                Manifest.permission.READ_MEDIA_VIDEO,  // If accessing videos
                Manifest.permission.READ_MEDIA_AUDIO   // If accessing audio
            )
        } else {
            arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        }
    }

    private fun getContactBitmapFromURI(context: Context, uri: Uri?): Bitmap? {
        try {
            if (uri != null) {
                if (mCameraOrGallery.equals(GALLERYTEXT)) {
                    val input = context.contentResolver.openInputStream(uri) ?: return null
                    val bitmap = BitmapFactory.decodeStream(input)
                    return bitmap
                }

                return CommonUtils.decodeFile(capturedImage!!.absolutePath)
            }

        } catch (e: FileNotFoundException) {
            e.printStackTrace()
        }
        return null
    }

    private fun saveBitmapIntoSDCardImage(finalBitmap: Bitmap): File {

        val tsLong = System.currentTimeMillis() / 1000
        val ts = tsLong.toString()

        val cw = ContextWrapper(iStockApplication.appController)
        val directory = cw.getDir("imageDir", Context.MODE_PRIVATE)
        val myDir = File(directory, "iStock_images")

        myDir.mkdirs()
        val fname = mPVData.assetNo + "_$ts" + ".png" // need
        val file = File(myDir, fname)

        try {
            val out = FileOutputStream(file)
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            out.flush()
            out.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return file
    }

    private fun recognizeText(image: InputImage) {

        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val result = recognizer.process(image)
            .addOnSuccessListener { visionText ->
                processTextBlock(visionText)
            }
            .addOnFailureListener { e ->
                Log.e("", "recognizeText addOnFailureListener==>> " + e.message)
            }
        // [END run_detector]
    }

    private fun processTextBlock(result: Text) {
        val resultText = result.text
        var tempText = ""

        for (block in result.textBlocks) {
            val blockText = block.text
            val blockCornerPoints = block.cornerPoints
            val blockFrame = block.boundingBox

            Log.e("", "processTextBlock blockText==>> $blockText")


            for (line in block.lines) {
                val lineText = line.text
                val lineCornerPoints = line.cornerPoints
                val lineFrame = line.boundingBox

                Log.e("", "processTextBlock lineText==>> $lineText")

                if (tempText.isEmpty()) {
                    tempText = lineText
                } else {
                    tempText = tempText + "\n" + lineText
                }

                for (element in line.elements) {
                    val elementText = element.text
                    val elementCornerPoints = element.cornerPoints
                    val elementFrame = element.boundingBox

                    Log.e("", "processTextBlock ==>> $elementText")


                }
            }
        }

        if (mAction.equals(NAMEPLATE)) {
            mPVData.assetImages.namePlateText!!.add(tempText)
            binding.namePlateOneTvValue.text =
                binding.namePlateOneTvValue.text.toString().trim() + "\n" + tempText
        } else if (mAction.equals(NAMEPLATE1)) {
            mPVData.assetImages.namePlateTextTwo!!.add(tempText)
            binding.namePlateTwoTvValue.text =
                binding.namePlateTwoTvValue.text.toString().trim() + "\n" + tempText
        }

    }

    lateinit var bomPageAdapter: BOMPageAdapter


    private fun initViewPager() {

        if (mPVData.bomModel!!.size == 0) {
            val bomModel = BOMModel()
            bomModel.uniqueId = System.currentTimeMillis().toString()
            bomModel.equipmentId = mPVData.uniqueId
            mPVData.bomModel!!.add(bomModel)
        }

        bomPageAdapter =
            BOMPageAdapter(supportFragmentManager, mPVData.bomModel!!.size)

        binding.viewPager.adapter = bomPageAdapter
    }


    private fun observeViewModel() {
        siteViewModel.showError.observe(this) {
            Toast.makeText(this, it, Toast.LENGTH_SHORT).show()
            hideLoaderAlert()
        }


        locationViewModel.showError.observe(this) {
            Toast.makeText(this, it, Toast.LENGTH_SHORT).show()
            hideLoaderAlert()
        }



        classificationViewModel.showError.observe(this) {
            Toast.makeText(this, it, Toast.LENGTH_SHORT).show()
            hideLoaderAlert()
        }


        viewModel.showSuccess.observe(this, Observer { countries ->
            countries?.let {
//                data = it
                updateData()
            }
        })
        viewModel.showError.observe(this, Observer { isError ->
            Toast.makeText(this, isError, Toast.LENGTH_SHORT).show()
            updateData()
        })

        viewModel.showLoading.observe(this, Observer { isLoading ->
            isLoading?.let {
                 if (it) {
                    showLoaderAlert(this, "Loading....")
                } else {
                     hideLoaderAlert()
                }
            }
        })

        fileUploadViewModel.showSuccess.observe(this, Observer { countries ->
            countries?.let {
                if (it.isNotEmpty()) {
                    when (mAction) {
                        ASSETS -> {
                            mPVData.assetImages.assetImage.add(it)
                            loadRecyclerView(mAction)
                        }

                        ASSETSMAXIMO -> {
                            mPVData.assetImages.matImgs.add(it)
                            loadRecyclerView(mAction)
                        }

                        NAMEPLATE -> {
                            mPVData.assetImages.namePlateImge!!.add(it)
                            loadRecyclerView(mAction)
                        }

                        NAMEPLATE1 -> {
                            mPVData.assetImages.namePlateImgeTwo.add(it)
                            loadRecyclerView(mAction)
                        }

                        addOldTag -> {
                            mPVData.assetImages.oldTagImage!!.add(it)
                            loadRecyclerView(mAction)
                        }

                        addnewTag -> {
                            mPVData.assetImages.newTagImage.add(it)
                            loadRecyclerView(mAction)
                        }

                        captureCorrosion -> {
                            mPVData.assetCondition!!.corrosionImage.add(it)
                            loadRecyclerView(mAction)
                        }

                        captureDamage -> {
                            mPVData.assetCondition!!.damageImage.add(it)
                            loadRecyclerView(mAction)
                        }

                        captureLeakage -> {
                            mPVData.assetCondition!!.leakageImage.add(it)
                            loadRecyclerView(mAction)
                        }

                        captureTemprature -> {
                            mPVData.assetCondition!!.temparatureImage.add(it)
                            loadRecyclerView(mAction)
                        }
                    }
                    fileUploadViewModel.showSuccess.postValue("")
                }


            }
        })
        fileUploadViewModel.showError.observe(this, Observer { isError ->
            Toast.makeText(this, isError, Toast.LENGTH_SHORT).show()
        })
        fileUploadViewModel.showLoading.observe(this, Observer { isLoading ->
            isLoading?.let {
               if (it) {
                   showLoaderAlert(this,"Loading....")
                } else {
                   hideLoaderAlert()
                }
            }
        })


        getNounViewModel.showSuccessAttributes.observe(this, Observer { idModifier ->
            idModifier?.let {
                if (it.isNotEmpty()) {
                    mPVData.characteristics!!.clear()
                    mPVData.characteristics!!.addAll(it)
                    updateRecyclerView()
                }else{
                    mPVData.characteristics!!.clear()
                    updateRecyclerView()
                }
            }
        })


        getNounViewModel.showError.observe(this, Observer { isError ->
            Toast.makeText(this, isError, Toast.LENGTH_SHORT).show()
        })


    }


    private fun updateRecyclerView() {
        mPVData.characteristics?.let {
            binding.idAttribute.layoutManager = LinearLayoutManager(this)
            binding.idAttribute.adapter = AttributesAdapter(it, "mobile")
        }

    }


    private fun loadRecyclerView(action: String) {
        val horizontalLayoutManagaer =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        when (action) {
            ASSETS -> {
                binding.rcyAssets.layoutManager = horizontalLayoutManagaer
                binding.rcyAssets.adapter = CustomAdapter(
                    mPVData.assetImages.assetImage,
                    this){

                }

            }

            ASSETSMAXIMO -> {
                binding.rcyAssets1.layoutManager = horizontalLayoutManagaer
                binding.rcyAssets1.adapter = CustomAdapter(
                    mPVData.assetImages.matImgs, this){

                }

            }

            NAMEPLATE -> {
                binding.rcyNamePlate.layoutManager = horizontalLayoutManagaer
                binding.rcyNamePlate.adapter = CustomAdapter(
                    mPVData.assetImages.namePlateImge!!, this){position->
                    if (position in mPVData.assetImages.namePlateText!!.indices) {
                        mPVData.assetImages.namePlateText!!.removeAt(position)
                        val updatedText = mPVData.assetImages.namePlateText!!.joinToString("\n")
                        binding.namePlateOneTvValue.text = updatedText
                    }

                }

            }

            NAMEPLATE1 -> {
                binding.rcyNamePlate1.layoutManager = horizontalLayoutManagaer
                binding.rcyNamePlate1.adapter = CustomAdapter(
                    mPVData.assetImages.namePlateImgeTwo, this){position->
                    if (position in mPVData.assetImages.namePlateTextTwo!!.indices) {
                        mPVData.assetImages.namePlateTextTwo!!.removeAt(position)
                        val updatedText = mPVData.assetImages.namePlateTextTwo!!.joinToString("\n")
                        binding.namePlateTwoTvValue.text = updatedText
                    }
                }

            }

            addOldTag -> {
                binding.rcyOldTag.layoutManager = horizontalLayoutManagaer
                binding.rcyOldTag.adapter = CustomAdapter(
                    mPVData.assetImages.oldTagImage!!, this){

                }

            }

            addnewTag -> {
                binding.rcynewTag.layoutManager = horizontalLayoutManagaer
                binding.rcynewTag.adapter = CustomAdapter(
                    mPVData.assetImages.newTagImage, this){

                }

            }

            captureCorrosion -> {
                binding.rcyCorrosion.layoutManager = horizontalLayoutManagaer
                binding.rcyCorrosion.adapter = CustomAdapter(
                    mPVData.assetCondition!!.corrosionImage, this){

                }

            }

            captureDamage -> {
                binding.rcyDamage.layoutManager = horizontalLayoutManagaer
                binding.rcyDamage.adapter = CustomAdapter(
                    mPVData.assetCondition!!.damageImage, this){

                }

            }

            captureLeakage -> {
                binding.rcyLeakage.layoutManager = horizontalLayoutManagaer
                binding.rcyLeakage.adapter = CustomAdapter(
                    mPVData.assetCondition!!.leakageImage, this){

                }

            }

            captureLeakageVideo->{
                binding.rcyLeakage.layoutManager = horizontalLayoutManagaer
                binding.rcyLeakage.adapter = CustomAdapter(
                    mPVData.assetCondition!!.leakageImage, this){

                }
            }

            captureTemprature -> {
                binding.rcyTemparature.layoutManager = horizontalLayoutManagaer
                binding.rcyTemparature.adapter = CustomAdapter(
                    mPVData.assetCondition!!.temparatureImage, this){

                }

            }

            captureTempratureVideo -> {
                binding.rcyTemparature.layoutManager = horizontalLayoutManagaer
                binding.rcyTemparature.adapter = CustomAdapter(
                    mPVData.assetCondition!!.temparatureImage, this){

                }

            }
        }
    }

    private fun startSpeechRecognition(target: EditText){
        targetTextView = target
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1)
        intent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 30000) // Adjust this value
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 25000)
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to text")
        try {
            speechResultLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this@VerificationDetailsMobileActivity, "Speech recognition not supported", Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            Toast.makeText(this@VerificationDetailsMobileActivity, "Permission denied", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this@VerificationDetailsMobileActivity, "Error: " + e.message, Toast.LENGTH_SHORT).show()
        }

    }

    private fun saveVideoIntoSDCard(context: Context, uri: Uri): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val videoDir = File(context.getExternalFilesDir(null), "Videos")
            if (!videoDir.exists()) {
                videoDir.mkdirs()
            }
            val videoFile = File(videoDir, "video_${System.currentTimeMillis()}.mp4")
            val outputStream = FileOutputStream(videoFile)

            val buffer = ByteArray(1024)
            var length: Int
            while (inputStream!!.read(buffer).also { length = it } > 0) {
                outputStream.write(buffer, 0, length)
            }
            outputStream.flush()
            outputStream.close()
            inputStream.close()
            videoFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun startRecording() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_RECORD_AUDIO_PERMISSION)
            return
        }

        elapsedTime = 0
        binding.tvTimer.text = "00:00"
        handler.post(updateTimerRunnable)
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        recordFilePath = "${externalCacheDir?.absolutePath}/audiorecord_$timestamp.3gp"

        mediaRecorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
            setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
            setOutputFile(recordFilePath)

            try {
                prepare()
            } catch (e: IOException) {
                e.printStackTrace()
            }

            start()
        }
    }

    private fun stopRecording() {
        handler.removeCallbacks(updateTimerRunnable)
        binding.tvTimer.text ="00.00"
        mediaRecorder.apply {
            stop()
            release()
        }
        val compressedFile = File(recordFilePath)
        logFileDetails(compressedFile)
    }

    private fun logFileDetails(compressedFile: File) {
        Log.d("Compressor", "File Name: ${compressedFile.name}")
        Log.d("Compressor", "File Path: ${compressedFile.path}")
        Log.d("Compressor", "File Absolute Path: ${compressedFile.absolutePath}")

        if (NetworkUtils.isConnected(context)) {
            fileUploadViewModel.uploadFile(compressedFile.name, compressedFile)
        } else {
//            saveImageData(compressedFile.absolutePath)
        }

    }


    private fun saveImageToLast15DaysFolder(imageUri: Uri, itemCode: String) {
        val resolver: ContentResolver = contentResolver
        val newFolder = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "iStocImages")
        if (!newFolder.exists()) {
            val created = newFolder.mkdirs()
            if (!created) {
                Log.e("FileError", "Failed to create folder: ${newFolder.absolutePath}")
                return
            }
        }

        try {
            val dateFormatter = SimpleDateFormat("dd-MM-yyyy_HH-mm-ss", Locale.getDefault())
            val timestamp = dateFormatter.format(Date())
            val filename = "${timestamp}_$itemCode.jpg"
            val targetFile = File(newFolder, filename)

            resolver.openInputStream(imageUri)?.use { inputStream ->
                targetFile.outputStream().use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }

            Log.d("FileSuccess", "Image saved to: ${targetFile.absolutePath}")
            deleteOldImages(newFolder)
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("FileError", "Error saving the image: ${e.message}")
        }
    }


    private fun deleteOldImages(folder: File) {
        val files = folder.listFiles()
        if (files.isNullOrEmpty()) return

        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -15) // Get the date 15 days ago
        val fifteenDaysAgo = calendar.timeInMillis

        for (file in files) {
            if (file.isFile && file.name.endsWith(".jpg")) {
                if (file.lastModified() < fifteenDaysAgo) {
                    val deleted = file.delete()
                    if (deleted) {
                        Log.d("FileCleanup", "Deleted old image: ${file.name}")
                    } else {
                        Log.e("FileCleanup", "Failed to delete: ${file.name}")
                    }
                }
            }
        }
    }

    private fun hitAiSearchApi(query: String) {
        if (NetworkUtils.isConnected(iStockApplication.appController!!)){
            showLoaderAlert(this,"Please wait loading...")
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val requestBody = AiSearch(query)
                    val response = AiSearchApiClient.apiService.searchAi(requestBody)
                    if (response.isSuccessful) {
                        val searchResults = response.body()
                        Log.d("AI Search Success", searchResults.toString())
                        withContext(Dispatchers.Main) {
                            val noun=response.body()!!.Noun
                            val modifier=response.body()!!.Modifier
                            binding.idModifier.text = modifier
                            binding.idNoune.text=noun
                            mPVData.modifier = modifier
                            mPVData.noun = noun
                            getNounViewModel.getAttributes(
                                mPVData.noun ?: "",
                                mPVData.modifier ?: "")
                            val gson = Gson()
                            val json = gson.toJson(response.body()!!.AttributeValue)
                            iStockApplication.appPreference!!.KEY_AI_Master = json

                            if (binding.nownModifierContainer.visibility == View.GONE) {
                                binding.nownModifierDropDown.performClick()
                            }

                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@VerificationDetailsMobileActivity, "Search failed! Try again.", Toast.LENGTH_SHORT).show()
                        }
                        Log.e("AI Search Error", "Failed to fetch results")
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@VerificationDetailsMobileActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                    Log.e("AI Search Exception", e.message.toString())
                }finally {
                    withContext(Dispatchers.Main) {
                        hideLoaderAlert()
                    }
                }
            }
        }else{
           showAlert(this, "Please Check Your Internet Connection!!")
        }
    }

    private fun processImage(uri: Uri) {
        val bitmap = MediaStore.Images.Media.getBitmap(contentResolver, uri)
        recognizeTextFromImage(bitmap)
    }
    private fun recognizeTextFromImage(bitmap: Bitmap) {
        showLoaderAlert(this, "Please wait, extracting text...")
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val vision = getVisionService()
                val outputStream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, outputStream)
                val byteString = ByteString.copyFrom(outputStream.toByteArray())

                val img = Image.newBuilder().setContent(byteString).build()
                val feature = Feature.newBuilder().setType(Feature.Type.TEXT_DETECTION).build()
                val request = AnnotateImageRequest.newBuilder().addFeatures(feature).setImage(img).build()

                val response = vision.batchAnnotateImages(listOf(request))
                val textAnnotations = response.responsesList.firstOrNull()?.textAnnotationsList

                if (!textAnnotations.isNullOrEmpty()) {
                    val detectedText = textAnnotations[0].description

                    // Call translation in background
                    val translatedText = withContext(Dispatchers.IO) {
                        translateText(detectedText, "en")
                    }

                    // Update UI
                    withContext(Dispatchers.Main) {
                        if (mAction == NAMEPLATE) {
                            mPVData.assetImages.namePlateText!!.add(translatedText)
                            binding.namePlateOneTvValue.text =
                                "${binding.namePlateOneTvValue.text.trim()}\n$translatedText"
                            hideLoaderAlert()
                        } else if (mAction == NAMEPLATE1) {
                            mPVData.assetImages.namePlateTextTwo!!.add(translatedText)
                            binding.namePlateTwoTvValue.text =
                                "${binding.namePlateTwoTvValue.text.trim()}\n$translatedText"
                            hideLoaderAlert()
                        }

                    }
                } else {
                    withContext(Dispatchers.Main) {
                        hideLoaderAlert()
                        Toast.makeText(this@VerificationDetailsMobileActivity, "No text found!", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    hideLoaderAlert()
                    Toast.makeText(this@VerificationDetailsMobileActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private suspend fun translateText(text: String, targetLang: String): String {
        return withContext(Dispatchers.IO) {
            try {
                val credentials = GoogleCredentials.fromStream(assets.open("trans.json"))
                val translateOptions = TranslateOptions.newBuilder().setCredentials(credentials).build()
                val translate = translateOptions.service

                val translation = translate.translate(text, Translate.TranslateOption.targetLanguage(targetLang))
                translation.translatedText
            } catch (e: Exception) {
                e.printStackTrace()
                "Translation Error"
            }
        }
    }


    private fun getVisionService(): ImageAnnotatorClient {
        val inputStream = this.assets.open("glens.json")
        val credentials = GoogleCredentials.fromStream(inputStream)
        return ImageAnnotatorClient.create(ImageAnnotatorSettings.newBuilder().setCredentialsProvider { credentials }.build())
    }


    override fun clickedItem(pos: Int) {
        binding.viewPager.currentItem = pos
    }
}