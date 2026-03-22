package com.ekaksher.smsforwarder.presentation.ui

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ekaksher.smsforwarder.R
import com.ekaksher.smsforwarder.databinding.ItemSmsMessageBinding
import com.ekaksher.smsforwarder.domain.model.SmsMessage
import com.ekaksher.smsforwarder.domain.model.SmsStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SmsMessageAdapter : ListAdapter<SmsMessage, SmsMessageAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSmsMessageBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(
        private val binding: ItemSmsMessageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())

        fun bind(sms: SmsMessage) {
            binding.tvSender.text = sms.sender
            binding.tvBody.text = sms.body
            binding.tvTimestamp.text = dateFormat.format(Date(sms.timestamp))

            val (statusText, colorRes) = when (sms.status) {
                SmsStatus.PENDING -> "PENDING" to R.color.status_pending
                SmsStatus.SENDING -> "SENDING" to R.color.status_sending
                SmsStatus.SENT -> "SENT" to R.color.status_sent
                SmsStatus.FAILED -> "FAILED (${sms.retryCount}/3)" to R.color.status_failed
            }

            binding.tvStatusBadge.text = statusText
            val bg = GradientDrawable().apply {
                cornerRadius = 12f
                setColor(ContextCompat.getColor(binding.root.context, colorRes))
            }
            binding.tvStatusBadge.background = bg
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<SmsMessage>() {
        override fun areItemsTheSame(oldItem: SmsMessage, newItem: SmsMessage) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: SmsMessage, newItem: SmsMessage) =
            oldItem == newItem
    }
}
