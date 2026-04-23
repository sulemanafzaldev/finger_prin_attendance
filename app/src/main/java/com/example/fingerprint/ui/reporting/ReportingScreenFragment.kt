package com.example.fingerprint.ui.reporting

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.fingerprint.R
import com.example.fingerprint.adapter.UserHistoryAdapter
import com.example.fingerprint.databinding.FragmentReportingScreenBinding
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ReportingScreenFragment : Fragment() {

    private var _binding: FragmentReportingScreenBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ReportingViewModel by viewModels()


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportingScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.ivBack.setOnClickListener {
            findNavController().navigateUp()
        }

        setupObservers()

        viewModel.loadReportData()
    }

    private fun setupObservers() {
        viewModel.reportStats.observe(viewLifecycleOwner) { stats ->
            binding.tvTotalUsers.text = stats.totalUsers.toString()
            binding.tvTotalScans.text = stats.totalScans.toString()
            binding.tvSuccessRate.text = "${stats.successRate}%"

            if (stats.dailyEntries.isNotEmpty()) {
                updateChart(stats.dailyEntries, stats.chartLabels)
            }

            if (stats.recentAttendance.isNotEmpty()) {
                val adapter = UserHistoryAdapter(stats.recentAttendance)
                binding.rvActiveEmployees.adapter = adapter
                binding.rvActiveEmployees.isNestedScrollingEnabled = false
            }
        }
    }
    private fun updateChart(dailyData: List<BarEntry>, labels: List<String>) {
        val dataSet = BarDataSet(dailyData, getString(R.string.str_daily_scans)).apply {
            color = Color.parseColor("#4CAF50")
            valueTextColor = Color.BLACK
            valueTextSize = 10f
        }

        binding.barChart.apply {
            data = BarData(dataSet)
            description.isEnabled = false
            legend.isEnabled = false
            setFitBars(true)

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity = 1f
                textColor = Color.DKGRAY
                valueFormatter = com.github.mikephil.charting.formatter.IndexAxisValueFormatter(labels)
            }

            axisLeft.apply {
                setDrawGridLines(true)
                gridColor = Color.parseColor("#EEEEEE")
                axisMinimum = 0f
            }
            axisRight.isEnabled = false

            animateY(1000)
            invalidate()
        }
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}