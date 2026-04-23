package com.example.fingerprint.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.fingerprint.adapter.DataSyncAdapter
import com.example.fingerprint.databinding.FragmentServerConfigurationBinding
import com.example.fingerprint.utils.SyncDataWorker
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.TimeUnit

@AndroidEntryPoint
class ServerConfigurationFragment : Fragment() {

    private var _binding: FragmentServerConfigurationBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ServerConfigurationViewModel by viewModels()
    private lateinit var syncAdapter: DataSyncAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentServerConfigurationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        syncAdapter = DataSyncAdapter()

        binding.rvDataSync.layoutManager = LinearLayoutManager(requireContext())
        binding.rvDataSync.adapter = syncAdapter

        viewModel.syncStatusList.observe(viewLifecycleOwner, Observer { list ->
            syncAdapter.submitList(list)
        })

        viewModel.loadSyncStatus()

        binding.btnSyncNow.setOnClickListener {
            triggerManualSync()
            Toast.makeText(requireContext(), "Sync Started...", Toast.LENGTH_SHORT).show()
        }

        binding.switchAutoSync.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                setupPeriodicSync()
            } else {
                WorkManager.getInstance(requireContext()).cancelUniqueWork("AutoSyncWork")
            }
        }

        observeManualSync()
    }

    private fun triggerManualSync() {
        val syncRequest = OneTimeWorkRequestBuilder<SyncDataWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .addTag("MANUAL_SYNC")
            .build()

        WorkManager.getInstance(requireContext()).enqueueUniqueWork(
            "ManualSyncWork",
            ExistingWorkPolicy.REPLACE,
            syncRequest
        )
    }

    private fun setupPeriodicSync() {
        val periodicRequest = PeriodicWorkRequestBuilder<SyncDataWorker>(15, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        WorkManager.getInstance(requireContext()).enqueueUniquePeriodicWork(
            "AutoSyncWork",
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }

    private fun observeManualSync() {
        WorkManager.getInstance(requireContext())
            .getWorkInfosByTagLiveData("MANUAL_SYNC")
            .observe(viewLifecycleOwner) { workInfos ->
                val workInfo = workInfos.lastOrNull() ?: return@observe

                if (workInfo.state.isFinished) {
                    viewModel.loadSyncStatus()
                    Toast.makeText(requireContext(), "Sync Completed", Toast.LENGTH_SHORT).show()
                }
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}




/*
package com.example.fingerprint.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.fingerprint.adapter.DataSyncAdapter
import com.example.fingerprint.data.DataSyncModel
import com.example.fingerprint.databinding.FragmentServerConfigurationBinding
import com.example.fingerprint.utils.SyncDataWorker
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.TimeUnit

@AndroidEntryPoint
class ServerConfigurationFragment : Fragment() {

    private var _binding: FragmentServerConfigurationBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentServerConfigurationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Sync Now Button (One time sync)
        binding.btnSyncNow.setOnClickListener {
            triggerManualSync()
            Toast.makeText(requireContext(), "Sync Started...", Toast.LENGTH_SHORT).show()
        }

        // Auto Sync Switch (15 mins interval)
        binding.switchAutoSync.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                setupPeriodicSync()
            } else {
                WorkManager.getInstance(requireContext()).cancelUniqueWork("AutoSyncWork")
            }
        }
    }

    private fun triggerManualSync() {
        val syncRequest = OneTimeWorkRequestBuilder<SyncDataWorker>()
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            )
            .build()

        WorkManager.getInstance(requireContext()).enqueue(syncRequest)
    }

    private fun setupPeriodicSync() {
        val periodicRequest = PeriodicWorkRequestBuilder<SyncDataWorker>(1, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            )
            .build()

        WorkManager.getInstance(requireContext()).enqueueUniquePeriodicWork(
            "AutoSyncWork",
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }
}*/
