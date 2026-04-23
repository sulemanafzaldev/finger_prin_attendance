package com.example.fingerprint.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.fingerprint.R
import com.example.fingerprint.data.local.db.attandece.AttendanceEntity
import com.google.android.material.card.MaterialCardView

class UserHistoryAdapter(
    private val list: List<AttendanceEntity>
) : RecyclerView.Adapter<UserHistoryAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val cardView: MaterialCardView = itemView.findViewById(R.id.cardView)
        val tvId: TextView = itemView.findViewById(R.id.tvId)
        val tvName: TextView = itemView.findViewById(R.id.tvName)
        val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        val tvTimeIn: TextView = itemView.findViewById(R.id.tvTimeIn)
        val tvTimeOut: TextView = itemView.findViewById(R.id.tvTimeOut)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.layout_user_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]

        holder.tvId.text = "ID: ${item.empId}"
        holder.tvName.text = item.fullName
        holder.tvDate.text = item.date
        holder.tvStatus.text = item.status
        holder.tvTimeIn.text = item.timeIn
        holder.tvTimeOut.text = item.timeOut

        // Status Styling Logic
        when (item.status.lowercase()) {
            "present" -> {
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_present)
                holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#2E7D32")) // Dark Green
            }

            "late" -> {
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_late)
                holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#EF6C00")) // Dark Orange
            }

            "absent" -> {
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status_absent)
                holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#C62828")) // Dark Red
            }

            else -> {
                holder.tvStatus.setBackgroundResource(R.drawable.bg_status) // Default
                holder.tvStatus.setTextColor(android.graphics.Color.GRAY)
            }
        }
    }
    /*
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {

            val item = list[position]

            holder.tvStatus.text = item.status

            when (item.status.lowercase()) {
                "present" -> {
                    holder.tvStatus.setTextColor(android.graphics.Color.GREEN)
                }

                "late" -> {
                    holder.tvStatus.setTextColor(android.graphics.Color.RED)
                }

                else -> {
                    holder.tvStatus.setTextColor(android.graphics.Color.GRAY)
                }
            }
            holder.tvId.text = "ID: ${item.empId}"
            holder.tvName.text = item.fullName
            holder.tvDate.text = item.date
            holder.tvStatus.text = item.status
            holder.tvTimeIn.text = item.timeIn
            holder.tvTimeOut.text = item.timeOut
        }
    */

    override fun getItemCount(): Int = list.size
}
