package com.ekaksher.smsforwarder.presentation.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.ekaksher.smsforwarder.R
import com.ekaksher.smsforwarder.databinding.ActivityMainBinding
import com.ekaksher.smsforwarder.presentation.viewmodel.MainViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private val adapter = SmsMessageAdapter()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (!results.all { it.value }) {
            Toast.makeText(this, "SMS permissions required", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupListeners()
        requestPermissions()
        requestBatteryOptimizationExemption()
        observeState()
    }

    private fun setupRecyclerView() {
        binding.rvMessages.layoutManager = LinearLayoutManager(this)
        binding.rvMessages.adapter = adapter
    }

    private fun setupListeners() {
        binding.etSenderEmail.doAfterTextChanged {
            viewModel.setSenderEmail(it?.toString() ?: "")
        }

        binding.etAppPassword.doAfterTextChanged {
            viewModel.setAppPassword(it?.toString() ?: "")
        }

        binding.etRecipientEmail.doAfterTextChanged {
            viewModel.setRecipientEmail(it?.toString() ?: "")
        }

        binding.etFilterRegex.doAfterTextChanged {
            viewModel.setFilterRegex(it?.toString()?.takeIf { s -> s.isNotBlank() })
        }

        binding.btnToggle.setOnClickListener {
            viewModel.toggleForwarding()
        }

        binding.btnTestSms.setOnClickListener {
            viewModel.sendTestSms()
            Toast.makeText(this, "Test email queued!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }

    private fun requestBatteryOptimizationExemption() {
        val pm = getSystemService(PowerManager::class.java)
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.isForwardingEnabled.collect { enabled ->
                        binding.tvStatus.text = if (enabled) getString(R.string.status_active) else getString(R.string.status_inactive)
                        binding.tvStatus.setTextColor(getColor(if (enabled) R.color.status_sent else R.color.status_failed))
                        binding.btnToggle.text = if (enabled) getString(R.string.btn_stop) else getString(R.string.btn_start)
                    }
                }

                launch {
                    viewModel.senderEmail.collect { email ->
                        if (binding.etSenderEmail.text?.toString() != email) {
                            binding.etSenderEmail.setText(email)
                        }
                    }
                }

                launch {
                    viewModel.appPassword.collect { password ->
                        if (binding.etAppPassword.text?.toString() != password) {
                            binding.etAppPassword.setText(password)
                        }
                    }
                }

                launch {
                    viewModel.recipientEmail.collect { email ->
                        if (binding.etRecipientEmail.text?.toString() != email) {
                            binding.etRecipientEmail.setText(email)
                        }
                    }
                }

                launch {
                    viewModel.filterRegex.collect { regex ->
                        if (binding.etFilterRegex.text?.toString() != (regex ?: "")) {
                            binding.etFilterRegex.setText(regex ?: "")
                        }
                    }
                }

                launch {
                    viewModel.messages.collect { messages ->
                        adapter.submitList(messages)
                        binding.tvEmpty.isVisible = messages.isEmpty()
                        binding.rvMessages.isVisible = messages.isNotEmpty()
                    }
                }

                launch {
                    viewModel.pendingCount.collect { count ->
                        binding.tvPendingCount.text = "Pending: $count"
                    }
                }
            }
        }
    }
}
