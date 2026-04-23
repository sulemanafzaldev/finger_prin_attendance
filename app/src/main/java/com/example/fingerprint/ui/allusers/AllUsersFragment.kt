package com.example.fingerprint.ui.allusers

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fingerprint.R
import com.example.fingerprint.adapter.AllUsersAdapter
import com.example.fingerprint.data.local.db.EmployeeEntity
import com.example.fingerprint.databinding.FragmentAllUsersBinding
import com.example.fingerprint.utils.MainViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AllUsersFragment : Fragment() {

    private var _binding: FragmentAllUsersBinding? = null
    private val binding get() = _binding!!

    private val usersVm: AllUsersViewModel by viewModels()
    private val deleteVm: DeleteUserViewModel by viewModels()
    private val fingerViewModel: MainViewModel by activityViewModels()

    private lateinit var adapter: AllUsersAdapter
    private var selectedStatus: String = "All"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAllUsersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupAdapter()
        setupObservers()
        setupSearch()
        setupFilters()

        binding.tvFilterAll.text = "All (0)"
        binding.tvFilterPresent.text = "Present (0)"
        binding.tvFilterAbsent.text = "Absent (0)"

        updateFilterState("All")
    }

    private fun setupAdapter() {
        adapter = AllUsersAdapter(
            initialList = emptyList(),
            onClick = { user ->
                val bundle = Bundle().apply {
                    putString("empId", user.empId)
                    putString("fullName", user.fullName)
                    putString("department", user.department)
                    putString("role", user.role)

                }
                findNavController().navigate(
                    R.id.action_allUsersFragment_to_userHistoryFragment,
                    bundle
                )
            },
            onMoreClick = { anchor, user ->
                showPopupMenu(anchor, user)
            },
            // 3. Yahan listener implement karein
            onListChanged = { isEmpty ->
                updateEmptyState(isEmpty)
            }
        )

        binding.rvAllUser.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAllUser.adapter = adapter
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        if (isEmpty) {
            binding.rvAllUser.visibility = View.GONE
            binding.tvEmpty.visibility = View.VISIBLE
            binding.tvEmpty.text = "No users found"
        } else {
            binding.rvAllUser.visibility = View.VISIBLE
            binding.tvEmpty.visibility = View.GONE
        }
    }

    private fun setupFilters() {
        binding.tvFilterAll.setOnClickListener {
            selectedStatus = "All"
            adapter.filterByStatus("All")
            adapter.filterByQuery(binding.etSearch.text?.toString().orEmpty())
            updateFilterState("All")
        }

        binding.tvFilterPresent.setOnClickListener {
            selectedStatus = "Present"
            adapter.filterByStatus("Present")
            adapter.filterByQuery(binding.etSearch.text?.toString().orEmpty())
            updateFilterState("Present")
        }

        binding.tvFilterAbsent.setOnClickListener {
            selectedStatus = "Absent"
            adapter.filterByStatus("Absent")
            adapter.filterByQuery(binding.etSearch.text?.toString().orEmpty())
            updateFilterState("Absent")
        }
    }

    private fun updateFilterState(state: String) {
        // 1. Reset all to default (Gray text, Transparent/Light background)
        val defaultTextColor = ContextCompat.getColor(requireContext(), R.color.gray)
        val selectedTextColor = ContextCompat.getColor(requireContext(), R.color.white)
        val selectedBg = R.drawable.bg_filter_selected // Create this drawable for rounded corners

        val filters = listOf(binding.tvFilterAll, binding.tvFilterPresent, binding.tvFilterAbsent)

        filters.forEach {
            it.setTextColor(defaultTextColor)
            it.background = null // or set to a default transparent background
        }

        when (state) {
            "All" -> {
                binding.tvFilterAll.setTextColor(selectedTextColor)
                binding.tvFilterAll.setBackgroundResource(selectedBg)
            }

            "Present" -> {
                binding.tvFilterPresent.setTextColor(selectedTextColor)
                binding.tvFilterPresent.setBackgroundResource(selectedBg)
            }

            "Absent" -> {
                binding.tvFilterAbsent.setTextColor(selectedTextColor)
                binding.tvFilterAbsent.setBackgroundResource(selectedBg)
            }
        }
    }

    private fun setupObservers() {
        usersVm.users.observe(viewLifecycleOwner) { users ->
            val list = users.orEmpty()
            adapter.submitList(list)

            // "All" count yahan update karein
            binding.tvFilterAll.text = "All (${list.size})"

            binding.rvAllUser.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
            binding.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }

        // Present count observer
        usersVm.presentCount.observe(viewLifecycleOwner) { count ->
            val safeCount = count ?: 0
            binding.tvFilterPresent.text = "Present ($safeCount)"
        }

        // Absent count observer
        usersVm.absentCount.observe(viewLifecycleOwner) { count ->
            val safeCount = count ?: 0
            binding.tvFilterAbsent.text = "Absent ($safeCount)"
        }
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Use the correct method names
                adapter.filterByStatus(selectedStatus)
                adapter.filterByQuery(s?.toString().orEmpty())
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun showPopupMenu(anchor: View, user: EmployeeEntity) {
        val popup = androidx.appcompat.widget.PopupMenu(requireContext(), anchor)
        popup.menuInflater.inflate(R.menu.user_item_menu, popup.menu)

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_delete -> {
                    showDeleteDialog(user)
                    true
                }

                else -> false
            }
        }

        popup.show()
    }

    private fun showDeleteDialog(user: EmployeeEntity) {
        val message = "${getString(R.string.text_user_id)}: ${user.empId}\n" +
                "${getString(R.string.str_name)}: ${user.fullName}\n\n" +
                getString(R.string.str_delete_finger)

        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.str_delete_finger))
            .setMessage(message)
            .setPositiveButton(getString(R.string.str_delete_mb)) { _, _ ->
                deleteVm.deleteUser(user.empId)
            }
            .setNegativeButton(getString(R.string.str_cancel), null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}