package com.example.fingerprint.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.fingerprint.R
import com.example.fingerprint.adapter.UserHistoryAdapter
import com.example.fingerprint.databinding.FragmentUserHistoryBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class UserHistoryFragment : Fragment() {

    private var _binding: FragmentUserHistoryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: UserHistoryViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUserHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        val empId = arguments?.getString("empId") ?: return
        val department = arguments?.getString("department") ?: return
        val fullName = arguments?.getString("fullName") ?: return

        binding.tvUserDesi.text = department
        binding.tvUserName.text = fullName

        binding.ivBack.setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }


        viewModel.history.observe(viewLifecycleOwner) { list ->
            if (!list.isNullOrEmpty()) {
                if (!list.isNullOrEmpty()) {
                    val user = list[0]
                    binding.tvUserName.text = user.fullName
                    binding.tvEmpIdHeader.text = "${user.empId}"

                    binding.tvAvatar.text = user.fullName.split(" ").filter { it.isNotEmpty() }
                        .map { it[0] }.joinToString("").uppercase()

                    val presentCount = list.count {
                        it.status.equals("present", ignoreCase = true)
                    }
                    val cardPresent = binding.layoutStats.findViewById<View>(R.id.cardPresent)
                    cardPresent.findViewById<TextView>(R.id.tvStatValue).apply {
                        text = presentCount.toString()
                        setTextColor(ContextCompat.getColor(requireContext(), R.color.blue))
                    }
                    cardPresent.findViewById<TextView>(R.id.tvStatLabel).text = "Present"

                    val absentCount = list.count { it.status.equals("absent", ignoreCase = true) }
                    val cardAbsent = binding.layoutStats.findViewById<View>(R.id.cardAbsent)
                    cardAbsent.findViewById<TextView>(R.id.tvStatValue).apply {
                        text = absentCount.toString()
                        setTextColor(
                            ContextCompat.getColor(
                                requireContext(),
                                android.R.color.holo_red_dark
                            )
                        )
                    }
                    cardAbsent.findViewById<TextView>(R.id.tvStatLabel).text = "Absent"

                    val rate = if (list.isNotEmpty()) (presentCount * 100 / list.size) else 0
                    val cardRate = binding.layoutStats.findViewById<View>(R.id.cardRate)
                    cardRate.findViewById<TextView>(R.id.tvStatValue).text = "$rate%"
                    cardRate.findViewById<TextView>(R.id.tvStatLabel).text = "Rate"

                    val status = user.status.lowercase()
                    if (status == "present") {
                        binding.tvStatusBadge.text = "Present Today"
                        binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_green)
                        binding.tvStatusBadge.setTextColor(
                            ContextCompat.getColor(
                                requireContext(),
                                R.color.teal_200
                            )
                        )
                    } else {
                        binding.tvStatusBadge.text = "Absent Today"
                        binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_green)
                        binding.tvStatusBadge.setTextColor(
                            ContextCompat.getColor(
                                requireContext(),
                                android.R.color.holo_red_dark
                            )
                        )
                    }
                }
            }

            binding.rvUserHistory.adapter = UserHistoryAdapter(list)
        }
        binding.tvFilterAll.setOnClickListener { updateFilterState("All", empId) }
        binding.tvFilterPresent.setOnClickListener { updateFilterState("Present", empId) }
        binding.tvFilterAbsent.setOnClickListener { updateFilterState("Absent", empId) }

        binding.btnPickDate.setOnClickListener {
            val cal = java.util.Calendar.getInstance()
            android.app.DatePickerDialog(
                requireContext(),
                { _, y, m, d ->
                    val date = String.format("%02d-%02d-%04d", d, m + 1, y)
                    viewModel.loadByDate(empId, date)
                },
                cal.get(java.util.Calendar.YEAR),
                cal.get(java.util.Calendar.MONTH),
                cal.get(java.util.Calendar.DAY_OF_MONTH)
            ).show()
        }

        binding.rvUserHistory.layoutManager =
            androidx.recyclerview.widget.LinearLayoutManager(requireContext())
        val userName = arguments?.getString("name") ?: "Employee"
        viewModel.syncAbsents()
        viewModel.loadHistory(empId)
    }


    private fun updateFilterState(state: String, empId: String) {
        val whiteColor = ContextCompat.getColor(requireContext(), android.R.color.white)
        val grayColor =
            ContextCompat.getColor(requireContext(), R.color.gray)
        val selectedBg = R.drawable.bg_filter_selected

        val filters = listOf(binding.tvFilterAll, binding.tvFilterPresent, binding.tvFilterAbsent)
        filters.forEach {
            it.setTextColor(grayColor)
            it.background = null
        }

        when (state) {
            "All" -> {
                binding.tvFilterAll.setTextColor(whiteColor)
                binding.tvFilterAll.setBackgroundResource(selectedBg)
                viewModel.loadHistory(empId)
            }

            "Present" -> {
                binding.tvFilterPresent.setTextColor(whiteColor)
                binding.tvFilterPresent.setBackgroundResource(selectedBg)
                viewModel.loadToday(empId)
            }

            "Absent" -> {
                binding.tvFilterAbsent.setTextColor(whiteColor)
                binding.tvFilterAbsent.setBackgroundResource(selectedBg)
                viewModel.loadAbsents(empId)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}