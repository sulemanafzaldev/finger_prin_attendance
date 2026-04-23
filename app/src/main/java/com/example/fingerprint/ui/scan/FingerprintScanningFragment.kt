package com.example.fingerprint.ui.scan

import android.app.AlertDialog
import android.content.res.ColorStateList
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.fingerprint.R
import com.example.fingerprint.utils.MainViewModel
import com.example.fingerprint.databinding.FragmentFingerprintScanningBinding
import com.example.fingerprint.ui.regsiter.RegisterViewModel
import com.example.fingerprint.utils.AppPreference
import com.example.fingerprint.utils.LocaleHelper
import com.fingerprint.algorithm.FingerAlgAPI
import com.fingerprint.driver.FingerApiFactory
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@AndroidEntryPoint
class FingerprintScanningFragment : Fragment() {

    private var _binding: FragmentFingerprintScanningBinding? = null
    private val binding get() = _binding!!

    private val fingerViewModel: MainViewModel by activityViewModels()
    private val scanViewModel: ScanAttendanceViewModel by viewModels()
    private val registerViewmodel: RegisterViewModel by viewModels()
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var isProcessing = false
    private var attendanceHandled = false
    private var resetJob: Job? = null
    private var timeJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFingerprintScanningBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        startDateTime()

        // Check if any user is registered
        checkIfUserRegistered()
        val role = arguments?.getString("user_role") ?: "employee"
        binding.btnEnglish.visibility = View.VISIBLE
        binding.btnArabic.visibility = View.VISIBLE

        binding.btnEnglish.setOnClickListener {
            updateLanguage("en")
        }
        binding.imgCalendar.setOnClickListener {
            logoutUser()
        }
        binding.btnArabic.setOnClickListener {
            updateLanguage("ar")
        }

        if (role == "admin") {
            binding.imgSetting.visibility = View.VISIBLE
            binding.imgSetting.setOnClickListener {
                // Navigate to reporting screen
            }
        } else {
            binding.imgSetting.visibility = View.GONE
        }

        setupScanner()
        observeFinger()
        observeUiEvents()

        fingerViewModel.detectFinger()


        tts = TextToSpeech(requireContext()) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isTtsReady = true

                val currentLang = resources.configuration.locales.get(0).language
                tts?.language = if (currentLang == "ar") Locale("ar") else Locale.ENGLISH

                tts?.setSpeechRate(0.9f)
            }
        }
    }

    private fun checkIfUserRegistered() {
        // Observe if there are any users registered
        registerViewmodel.totalEmployees.observe(viewLifecycleOwner) { count ->
            if (count == 0) {
                // No users are registered, show message and disable scanner
                binding.tvStatus.text = getString(R.string.str_no_user_registered)
                binding.ivFinger.visibility = View.GONE
                binding.lottieFinger.visibility = View.GONE
                binding.tvStatus.visibility = View.VISIBLE
            } else {
                // Users are registered, show the fingerprint scanner
                binding.tvStatus.text = getString(R.string.str_capture_fingerprint)
                binding.ivFinger.visibility = View.GONE
                binding.lottieFinger.visibility = View.VISIBLE
            }
        }
    }

    private fun startDateTime() {
        timeJob?.cancel()

        timeJob = lifecycleScope.launch {
            while (true) {
                val currentTime = System.currentTimeMillis()

                val timeFormat =
                    java.text.SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
                val dateFormat =
                    java.text.SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())

                val time = timeFormat.format(currentTime)
                val date = dateFormat.format(currentTime)

                binding.tvTime.text = time
                binding.tvDate.text = date

                delay(1000)
            }
        }
    }

    private fun updateLanguage(lang: String) {
        val currentLang = resources.configuration.locales.get(0).language
        if (currentLang != lang) {
            LocaleHelper.setLocale(requireContext(), lang)
            requireActivity().recreate()
        }
    }

    private fun setupScanner() {
        fingerViewModel.apply {
            changeAlgorithm("ISO")
            reloadHostDb("ISO")
            setFingerAlgAPI(FingerAlgAPI())
            setFingerApi(FingerApiFactory.getInstance(requireContext(), FingerApiFactory.USB))
            openDevice()
        }
        binding.lottieFinger.playAnimation()
    }

    private fun observeFinger() {
        fingerViewModel.log.observe(viewLifecycleOwner) { log ->
            if (log == null) return@observe
            val status = log.lowercase()

            if (!isProcessing && status.contains("no finger")) {
                binding.tvStatus.text = getString(R.string.str_place_your_finguer)
                fingerViewModel.detectFinger()
            }

            if (!isProcessing && status.contains("has finger")) {
                isProcessing = true
                attendanceHandled = false
                resetJob?.cancel()

                binding.tvStatus.text = getString(R.string.status_reading_finger)
                fingerViewModel.getFinalImage()
            }

            if (isProcessing && !attendanceHandled) {
                if (status.contains("failed") || status.contains("not found") || status.contains("error")) {
                    handleSearchFailed(getString(R.string.error_fingerprint_not_recognized))
                }
            }
        }

        fingerViewModel.bm.observe(viewLifecycleOwner) { bitmap ->
            if (bitmap != null && isProcessing && !attendanceHandled) {
                binding.lottieFinger.visibility = View.GONE
                binding.ivFinger.visibility = View.GONE
                binding.ivFinger.setImageBitmap(bitmap)

                binding.tvStatus.text = getString(R.string.status_searching_database)
                fingerViewModel.hostSearch()
            }
        }

        fingerViewModel.authMatchedUserId.observe(viewLifecycleOwner) { empId ->
            if (!isProcessing || attendanceHandled) return@observe
            if (empId != null && empId != "-1") {
                attendanceHandled = true
                val successMsg = getString(R.string.attendance_success_message, empId)
                //showAttendanceDialog(successMsg, true)
                updateScanningUI(true, successMsg)
                scanViewModel.handleAttendance(empId)
            } else if (empId == null) {
                val errorMsg = getString(R.string.error_user_not_registered)
                handleSearchFailed(errorMsg)
            }
        }
    }

    private fun updateScanningUI(isSuccess: Boolean, message: String) {
        if (_binding == null) return

        // Status text set karein
        binding.tvStatus.text = message
        if (!isSuccess) {
        }
        // Result ke waqt hum Lottie ko hi use karenge static icon ki jagah
        binding.lottieFinger.visibility = View.VISIBLE
        binding.ivFinger.visibility = View.GONE

        if (isSuccess) {
            // --- Success State ---
            binding.tvStatus.setTextColor(resources.getColor(R.color.green, null))

            // Background color change
            binding.viewCircleBg.backgroundTintList =
                ColorStateList.valueOf(resources.getColor(R.color.light_green_bg, null))

            // Success animation set karein
            binding.lottieFinger.setAnimation(R.raw.fingerprint_scanner)
            binding.lottieFinger.playAnimation()
            binding.lottieFinger.loop(false) // Success animation ek baar kafi hai

        } else {
            // --- Error State ---
            binding.tvStatus.setTextColor(resources.getColor(R.color.red, null))

            // Background color change
            binding.viewCircleBg.backgroundTintList =
                ColorStateList.valueOf(resources.getColor(R.color.light_red_bg, null))

            // Error animation set karein
            binding.lottieFinger.setAnimation(R.raw.error_fingerprint)
            binding.lottieFinger.playAnimation()
            binding.lottieFinger.loop(false)
        }
    }

    /*  private fun handleSearchFailed(reason: String) {
          if (attendanceHandled) return
          attendanceHandled = true

          // showAttendanceDialog(reason, false)
          updateScanningUI(false, reason)
          resetScanner()
      }*/
    private fun handleSearchFailed(reason: String) {
        if (attendanceHandled) return
        attendanceHandled = true

        updateScanningUI(false, reason)
        speak(reason)

        resetScanner() // Scanner ko wapis active karne ke liye
    }

    /*
        private fun observeUiEvents() {
            scanViewModel.uiEvent.observe(viewLifecycleOwner) { event ->
                event.getContentIfNotHandled()?.let { result ->

                    val finalMessage = if (result.messageResId != null) {
                        val args = result.formatArgs?.map { arg ->
                            if (arg is Int) getString(arg) else arg
                        }?.toTypedArray() ?: emptyArray()

                        getString(result.messageResId, *args)
                    } else {
                        result.message ?: ""
                    }

                    binding.tvStatus.text = finalMessage

                    // --- VOICE NOTE LOGIC ---
                    if (result.isSuccess) {
                        when (result.messageResId) {
                            R.string.str_welcome_msg -> playVoiceNote(R.raw.success_in)
                            R.string.str_goodbye_msg -> playVoiceNote(R.raw.success_out)
                            else -> playVoiceNote(R.raw.success_in) // Default success
                        }
                    } else {
                        playVoiceNote(R.raw.error)
                    }

                    showAttendanceDialog(finalMessage, result.isSuccess)
                }
            }
        }
    */
    private fun observeUiEvents() {
        scanViewModel.uiEvent.observe(viewLifecycleOwner) { event ->
            event.getContentIfNotHandled()?.let { result ->

                val finalMessage = if (result.messageResId != null) {
                    val args = result.formatArgs?.map { arg ->
                        if (arg is Int) getString(arg) else arg
                    }?.toTypedArray() ?: emptyArray()

                    getString(result.messageResId, *args)
                } else {
                    result.message ?: ""
                }

                // Message screen par text ki surat mein dikhta rahega
                binding.tvStatus.text = finalMessage

                /*   // --- VOICE NOTE LOGIC ---
                   if (result.isSuccess) {
                       when (result.messageResId) {
                           R.string.str_welcome_msg -> playVoiceNote(R.raw.success_in)
                           R.string.str_goodbye_msg -> playVoiceNote(R.raw.success_out)
                           else -> playVoiceNote(R.raw.success_in)
                       }
                   } else {
                       playVoiceNote(R.raw.error)
                   }*/
                if (result.isSuccess) {
                    when (result.messageResId) {
                        R.string.str_welcome_msg -> {
                            val name = result.formatArgs?.getOrNull(0)?.toString() ?: "User"
                            val time = result.formatArgs?.getOrNull(1)?.toString() ?: ""
                            speak("Welcome $name. Attendance marked at $time")
                        }

                        R.string.str_goodbye_msg -> {
                            val name = result.formatArgs?.getOrNull(0)?.toString() ?: "User"
                            val time = result.formatArgs?.getOrNull(1)?.toString() ?: ""
                            speak("Goodbye $name. Checkout at $time")
                        }
                    }
                } else {
                    speak("Error. Please try again")
                }

                // --- DIALOG KHATAM ---
                // Ab direct scanner reset hoga 3 seconds baad (jo resetScanner mein defined hai)
                resetScanner()
            }
        }
    }

    private fun resetScanner() {
        resetJob?.cancel()
        resetJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(3000) // 3 seconds tak result animation dikhayein

            if (_binding != null && isAdded) {
                isProcessing = false
                attendanceHandled = false

                // UI ko normal state mein wapis layein
                binding.tvStatus.setTextColor(resources.getColor(R.color.white, null))
                binding.tvStatus.text = getString(R.string.str_capture_fingerprint)
                binding.viewCircleBg.backgroundTintList = null // Default glow state

                // Wapis scanning animation set karein
                binding.lottieFinger.setAnimation(R.raw.fingerprint_scanner)
                binding.lottieFinger.loop(true)
                binding.lottieFinger.playAnimation()

                fingerViewModel.detectFinger()
            }
        }

    }

    private fun logoutUser() {
        val pre = AppPreference.getInstance(requireContext())
        pre.clearPreference()
        findNavController().navigate(R.id.loginFragment)
    }

    private fun showAttendanceDialog(message: String, isSuccess: Boolean) {
        if (!isAdded) return

        val builder = AlertDialog.Builder(requireContext())
        val title = if (isSuccess) {
            getString(R.string.dialog_title_success)
        } else {
            getString(R.string.dialog_title_alert)
        }
        builder.setTitle(title)
        builder.setMessage(message)
        builder.setCancelable(false)
        builder.setPositiveButton(getString(R.string.action_ok)) { dialog, _ ->
            dialog.dismiss()
            resetScanner()
        }

        val dialog = builder.create()
        dialog.show()

        viewLifecycleOwner.lifecycleScope.launch {
            delay(4000)
            if (dialog.isShowing) {
                dialog.dismiss()
                resetScanner()
            }
        }
    }

    private fun speak(message: String) {
        try {
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, null)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onStop() {
        super.onStop()
        resetJob?.cancel()
        fingerViewModel.closeDevice()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}