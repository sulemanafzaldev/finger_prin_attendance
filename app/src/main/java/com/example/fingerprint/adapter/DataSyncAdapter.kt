package com.example.fingerprint.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.fingerprint.R
import com.example.fingerprint.data.DataSyncModel
import com.example.fingerprint.databinding.LayoutDataSyncBinding

class DataSyncAdapter : RecyclerView.Adapter<DataSyncAdapter.DataSyncViewHolder>() {

    private val list = mutableListOf<DataSyncModel>()

    inner class DataSyncViewHolder(val binding: LayoutDataSyncBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DataSyncViewHolder {
        val binding = LayoutDataSyncBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DataSyncViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DataSyncViewHolder, position: Int) {
        val item = list[position]

        with(holder.binding) {
            tvDataTitle.text = "${item.title} day ${item.synDay}"
            tvDataCount.text = "${item.syncedCount}/${item.totalCount}"

            val progressPercent = if (item.totalCount > 0) {
                ((item.syncedCount.toFloat() / item.totalCount.toFloat()) * 100).toInt()
            } else {
                0
            }

            linearProgressIndicator.progress = progressPercent

            val context = root.context
            val statusColor = if (item.status.equals("sent", ignoreCase = true)) {
                context.getColor(R.color.green)
            } else {
                context.getColor(R.color.orange)
            }

            ivStatusIcon.setColorFilter(statusColor)
            linearProgressIndicator.setIndicatorColor(statusColor)
        }
    }

    override fun getItemCount(): Int = list.size

    fun submitList(newList: List<DataSyncModel>) {
        list.clear()
        list.addAll(newList)
        notifyDataSetChanged()
    }
}