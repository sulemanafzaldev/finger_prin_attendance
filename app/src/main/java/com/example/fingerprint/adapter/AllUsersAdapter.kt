package com.example.fingerprint.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.fingerprint.R
import com.example.fingerprint.data.local.db.EmployeeEntity
import com.example.fingerprint.databinding.LayoutAllUsersBinding
import java.util.Locale

class AllUsersAdapter(
    initialList: List<EmployeeEntity>,
    private val onClick: (EmployeeEntity) -> Unit,
    private val onMoreClick: ((anchor: View, user: EmployeeEntity) -> Unit)? = null,
    private val onListChanged: (isEmpty: Boolean) -> Unit
) : RecyclerView.Adapter<AllUsersAdapter.UserViewHolder>() {

    private var originalList: List<EmployeeEntity> = initialList
    private var filteredList: List<EmployeeEntity> = initialList

    private var currentQuery: String = ""
    private var currentStatus: String = "All" // Default is "All"

    inner class UserViewHolder(val binding: LayoutAllUsersBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val binding = LayoutAllUsersBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return UserViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = filteredList[position]
        val context = holder.binding.root.context

        with(holder.binding) {
            tvName.text = user.fullName.orEmpty()
            tvSubtitle.text = "${user.empId} · ${user.department.orEmpty()}"
            tvInitials.text = getInitials(user.fullName)
            tvRole.text = user.role

            // 1. Avatar Badge Logic (Show checkmark if present)
            ivUserStatus.visibility = if (user.isPresent) View.VISIBLE else View.GONE

            // 2. Main Status Pill Logic
            when {
                user.isPresent -> {
                    tvStatus.text = "Present"
                    tvStatus.setBackgroundResource(R.drawable.bg_status_present)
                    tvStatus.setTextColor(Color.parseColor("#22C55E")) // Green
                }

                else -> {
                    tvStatus.text = "Absent"
                    tvStatus.setBackgroundResource(R.drawable.bg_status_absent)
                    tvStatus.setTextColor(Color.parseColor("#EF4444")) // Red
                }
            }

            // 3. Sync Status Logic (Assuming your EmployeeEntity has an 'isSynced' boolean)
            // If your entity doesn't have this field yet, you'll need to add it.
            val isSynced = true // Replace with user.isSynced if available

            if (isSynced) {
                tvSync.text = "Synced"
                tvSync.setTextColor(Color.parseColor("#22C55E"))
                tvSync.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_check_small, 0)
                tvSync.compoundDrawableTintList =
                    ColorStateList.valueOf(Color.parseColor("#22C55E"))
            } else {
                tvSync.text = "Not Synced"
                tvSync.setTextColor(Color.parseColor("#64748B"))
                tvSync.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_cloud_off, 0)
                tvSync.compoundDrawableTintList =
                    ColorStateList.valueOf(Color.parseColor("#64748B"))
            }

            root.setOnClickListener { onClick(user) }
        }
    }

    override fun getItemCount(): Int = filteredList.size

    fun submitList(newList: List<EmployeeEntity>) {
        originalList = newList
        applyFilters()
    }

    fun filterByStatus(status: String) {
        currentStatus = status
        applyFilters()
    }

    fun filterByQuery(query: String) {
        currentQuery = query
        applyFilters()
    }

    private fun applyFilters() {
        val query = currentQuery.trim().lowercase(Locale.getDefault())

        filteredList = originalList
            .filter { user ->
                when (currentStatus) {
                    "Present" -> user.isPresent
                    "Absent" -> !user.isPresent
                    else -> true // "All" means no filter
                }
            }
            .filter { user ->
                val name = user.fullName.orEmpty().lowercase(Locale.getDefault())
                val id = user.empId.orEmpty().lowercase(Locale.getDefault())
                val department = user.department.orEmpty().lowercase(Locale.getDefault())

                // Check if the query matches any field
                name.contains(query) || id.contains(query) || department.contains(query)
            }

        notifyDataSetChanged()
        onListChanged(filteredList.isEmpty())
    }

    private fun getInitials(fullName: String?): String {
        if (fullName.isNullOrBlank()) return "--"

        val parts = fullName.trim()
            .split("\\s+".toRegex())
            .filter { it.isNotEmpty() }

        return when {
            parts.isEmpty() -> "--"
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.getDefault())
            else -> {
                val first = parts[0].firstOrNull()?.toString().orEmpty()
                val second = parts[1].firstOrNull()?.toString().orEmpty()
                (first + second).uppercase(Locale.getDefault())
            }
        }
    }
}