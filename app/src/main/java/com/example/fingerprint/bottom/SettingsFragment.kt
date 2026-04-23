package com.example.fingerprint.bottom

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.fingerprint.R
import com.example.fingerprint.databinding.FragmentSettingsBinding
import com.example.fingerprint.ui.history.UserHistoryViewModel
import com.example.fingerprint.ui.regsiter.RegisterActivity
import com.example.fingerprint.utils.AppPreference
import com.example.fingerprint.utils.MainViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MainViewModel by activityViewModels()
    val historyViewModel: UserHistoryViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val pref = AppPreference.getInstance(requireContext())
        val username = pref.getUserName()
        val email = pref.getEmail()
        val role = if (pref.isLoggedIn()) "Administrator" else "User"

        binding.tvAdminName.text = username ?: "N/A"
        binding.tvAdminEmail.text = email ?: "N/A"
        binding.tvAdminRole.text = role

        binding.llManagDevice.setOnClickListener {
            viewModel.getDeviceInfo()
            setupDeviceInfoObserver()
        }
        binding.llSyncData.setOnClickListener {
            findNavController().navigate(R.id.serverConfigurationFragment)
        }

        binding.llExportExcel.setOnClickListener {
            historyViewModel.exportAllAttendanceToExcel(requireContext())
        }

        binding.llAddUser.setOnClickListener {
            startActivity(Intent(requireContext(), RegisterActivity::class.java))
        }

        binding.llLogout.setOnClickListener {
            logoutUser()
        }
    }

    private fun logoutUser() {
        val pre = AppPreference.getInstance(requireContext())
        pre.clearPreference()
        findNavController().navigate(R.id.loginFragment)
    }

    private fun setupDeviceInfoObserver() {
        viewModel.log.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrEmpty()) {
                showInfoDialog("Device Info", message)
                viewModel.log.postValue(null)
            }
        }
    }

    private fun showSettingsDialog() {
        val options =
            arrayOf("SDK Version", "LFD Version", "Set Baud Rate", "OS Version", "Firmware Version")
        AlertDialog.Builder(requireContext())
            .setTitle("Select Action")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> viewModel.getSDKVersion()
                    1 -> viewModel.getLiveAlgVersion()
                    2 -> viewModel.setBaudRate()
                    3 -> viewModel.getOSVersion()
                    4 -> viewModel.getDeviceSerialNumber()
                }
            }
            .show()
    }

    private fun showInfoDialog(title: String, message: String) {
        AlertDialog.Builder(requireContext()).apply {
            setTitle(title)
            setMessage(message)
            setPositiveButton("OK", null)
            show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}