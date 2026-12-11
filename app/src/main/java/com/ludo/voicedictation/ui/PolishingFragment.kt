package com.ludo.voicedictation.ui

import android.os.Bundle
import android.text.format.Formatter
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.ludo.voicedictation.R
import com.ludo.voicedictation.asr.GenAiPromptPolisher
import com.ludo.voicedictation.asr.RecognitionDiagnostics
import com.ludo.voicedictation.asr.TranscriptFilter
import com.ludo.voicedictation.asr.TranscriptPolisher
import com.ludo.voicedictation.asr.TranscriptPolishingProvider
import com.ludo.voicedictation.data.AppPreferences
import com.ludo.voicedictation.databinding.TabPolishingBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class PolishingFragment : Fragment() {
    private data class FormConfiguration(
        val endpoint: String,
        val model: String
    )

    private var _binding: TabPolishingBinding? = null
    private val binding get() = _binding!!
    private lateinit var prefs: AppPreferences
    private val polisher = TranscriptPolisher()
    private var availability = GenAiPromptPolisher.Availability(
        status = null,
        supportsSystemPrompt = false,
        failed = false
    )
    private var availabilityChecked = false
    private var availabilityCheckJob: Job? = null
    private var modelDownloadJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = TabPolishingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = AppPreferences(requireContext())
        setupTranscriptRemoval()
        setupTranscriptFormattingControls()
        binding.switchPolishingEnabled.isChecked = prefs.transcriptPolishingEnabled
        binding.rgPolishingProvider.check(
            if (prefs.transcriptPolishingProvider == TranscriptPolishingProvider.ANDROID_GENAI) {
                R.id.radioPolishingOnDevice
            } else {
                R.id.radioPolishingHttp
            }
        )
        binding.etPolishingEndpoint.setText(prefs.transcriptPolishingEndpoint)
        binding.etPolishingModel.setText(prefs.transcriptPolishingModel)
        binding.etPolishingPrompt.setText(
            prefs.customTranscriptPolishingSystemPrompt ?: TranscriptPolisher.SYSTEM_PROMPT
        )

        binding.switchPolishingEnabled.setOnCheckedChangeListener { _, enabled ->
            if (enabled && prefs.transcriptPolishingProvider == TranscriptPolishingProvider.ANDROID_GENAI &&
                (!availabilityChecked || !availability.isAvailable)) {
                binding.switchPolishingEnabled.isChecked = false
                setAvailabilityStatus()
                return@setOnCheckedChangeListener
            }
            prefs.transcriptPolishingEnabled = enabled
            updateProviderControls()
        }
        binding.rgPolishingProvider.setOnCheckedChangeListener { _, checkedId ->
            prefs.transcriptPolishingProvider =
                if (checkedId == R.id.radioPolishingOnDevice) TranscriptPolishingProvider.ANDROID_GENAI
                else TranscriptPolishingProvider.HTTP_ENDPOINT
            updateProviderControls()
            autoSaveConfiguration()
        }
        binding.etPolishingEndpoint.doAfterTextChanged { autoSaveConfiguration() }
        binding.etPolishingModel.doAfterTextChanged { autoSaveConfiguration() }
        binding.etPolishingPrompt.doAfterTextChanged { autoSaveConfiguration() }
        binding.btnCheckOnDeviceAvailability.setOnClickListener { checkOnDeviceAvailability() }
        binding.btnDownloadOnDeviceModel.setOnClickListener { downloadOnDeviceModel() }
        binding.btnTestPolishing.setOnClickListener { testConnection() }
        binding.btnResetPolishingPrompt.setOnClickListener {
            prefs.customTranscriptPolishingSystemPrompt = null
            binding.etPolishingPrompt.setText(TranscriptPolisher.SYSTEM_PROMPT)
            binding.tilPolishingPrompt.error = null
            setStatus(getString(R.string.polishing_prompt_restored), isError = false)
        }
        updateProviderControls()
        checkOnDeviceAvailability()
    }

    private fun updateProviderControls() {
        val currentBinding = _binding ?: return
        val onDevice = prefs.transcriptPolishingProvider == TranscriptPolishingProvider.ANDROID_GENAI
        currentBinding.layoutRemotePolishing.visibility = if (onDevice) View.GONE else View.VISIBLE
        currentBinding.btnTestPolishing.visibility = if (onDevice) View.GONE else View.VISIBLE
        currentBinding.tvOnDevicePromptInfo.visibility = if (onDevice) View.VISIBLE else View.GONE
        currentBinding.btnDownloadOnDeviceModel.visibility =
            if (availabilityChecked && availability.status == FeatureStatus.DOWNLOADABLE) {
                View.VISIBLE
            } else {
                View.GONE
            }
        currentBinding.btnDownloadOnDeviceModel.isEnabled = modelDownloadJob?.isActive != true
        currentBinding.tvPolishingPrivacyHint.setText(
            if (onDevice) R.string.polishing_local_privacy_hint else R.string.polishing_privacy_hint
        )
        currentBinding.radioPolishingOnDevice.isEnabled =
            availabilityChecked && availability.isAvailable
        currentBinding.switchPolishingEnabled.isEnabled =
            !onDevice || availability.isAvailable || currentBinding.switchPolishingEnabled.isChecked
    }

    private fun checkOnDeviceAvailability() {
        val currentBinding = _binding ?: return
        if (modelDownloadJob?.isActive == true) return
        availabilityChecked = false
        currentBinding.btnCheckOnDeviceAvailability.isEnabled = false
        currentBinding.tvOnDeviceAvailability.setText(R.string.polishing_on_device_checking)
        updateProviderControls()
        availabilityCheckJob?.cancel()
        availabilityCheckJob = viewLifecycleOwner.lifecycleScope.launch {
            try {
                availability = GenAiPromptPolisher.checkAvailability()
                availabilityChecked = true
                setAvailabilityStatus()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                availability = GenAiPromptPolisher.Availability(
                    status = null,
                    supportsSystemPrompt = false,
                    failed = true
                )
                availabilityChecked = true
                RecognitionDiagnostics.recordFailure("status", e)
                setAvailabilityStatus()
            } finally {
                _binding?.btnCheckOnDeviceAvailability?.isEnabled = true
                updateProviderControls()
                availabilityCheckJob = null
            }
        }
    }

    private fun downloadOnDeviceModel() {
        val currentBinding = _binding ?: return
        if (modelDownloadJob?.isActive == true ||
            !availabilityChecked ||
            availability.status != FeatureStatus.DOWNLOADABLE) {
            return
        }

        currentBinding.btnCheckOnDeviceAvailability.isEnabled = false
        currentBinding.btnDownloadOnDeviceModel.isEnabled = false
        currentBinding.tvOnDeviceAvailability.setText(R.string.polishing_on_device_download_starting)
        modelDownloadJob = viewLifecycleOwner.lifecycleScope.launch {
            var downloadFailed = false
            try {
                GenAiPromptPolisher.downloadModel().collect { status ->
                    val activeBinding = _binding ?: return@collect
                    when (status) {
                        is DownloadStatus.DownloadStarted ->
                            activeBinding.tvOnDeviceAvailability.setText(
                                R.string.polishing_on_device_download_started
                            )
                        is DownloadStatus.DownloadProgress ->
                            activeBinding.tvOnDeviceAvailability.text = getString(
                                R.string.polishing_on_device_download_progress,
                                Formatter.formatShortFileSize(
                                    requireContext(),
                                    status.totalBytesDownloaded
                                )
                            )
                        DownloadStatus.DownloadCompleted ->
                            activeBinding.tvOnDeviceAvailability.setText(
                                R.string.polishing_on_device_download_finishing
                            )
                        is DownloadStatus.DownloadFailed -> {
                            downloadFailed = true
                            activeBinding.tvOnDeviceAvailability.setText(
                                R.string.polishing_on_device_download_failed
                            )
                        }
                    }
                }

                availability = GenAiPromptPolisher.checkAvailability()
                availabilityChecked = true
                setAvailabilityStatus()
                if (availability.status != FeatureStatus.AVAILABLE && downloadFailed) {
                    setAvailabilityStatus(
                        getString(R.string.polishing_on_device_download_failed),
                        isError = true
                    )
                } else if (availability.status == FeatureStatus.DOWNLOADABLE) {
                    setAvailabilityStatus(
                        getString(R.string.polishing_on_device_download_still_unavailable),
                        isError = true
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                RecognitionDiagnostics.recordFailure("download", e)
                try {
                    availability = GenAiPromptPolisher.checkAvailability()
                    availabilityChecked = true
                    setAvailabilityStatus()
                } catch (checkError: CancellationException) {
                    throw checkError
                } catch (checkError: Exception) {
                    RecognitionDiagnostics.recordFailure("availability", checkError)
                }
                setAvailabilityStatus(
                    getString(R.string.polishing_on_device_download_failed),
                    isError = true
                )
            } finally {
                modelDownloadJob = null
                _binding?.btnCheckOnDeviceAvailability?.isEnabled = true
                updateProviderControls()
            }
        }
    }

    private fun setAvailabilityStatus(
        overrideMessage: String? = null,
        isError: Boolean = false
    ) {
        val currentBinding = _binding ?: return
        val message = when {
            availability.failed -> getString(R.string.polishing_on_device_check_failed)
            availability.status == FeatureStatus.AVAILABLE && !availability.supportsSystemPrompt ->
                getString(R.string.polishing_on_device_system_prompt_unavailable)
            availability.status == FeatureStatus.AVAILABLE ->
                getString(R.string.polishing_on_device_available)
            availability.status == FeatureStatus.DOWNLOADABLE ->
                getString(R.string.polishing_on_device_downloadable)
            availability.status == FeatureStatus.DOWNLOADING ->
                getString(R.string.polishing_on_device_downloading)
            else -> getString(R.string.polishing_on_device_unavailable)
        }
        currentBinding.tvOnDeviceAvailability.text = overrideMessage ?: message
        currentBinding.tvOnDeviceAvailability.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (availability.isAvailable && !isError) R.color.success else R.color.warning
            )
        )
        updateProviderControls()
    }

    private fun setupTranscriptRemoval() {
        binding.etTranscriptRemovals.apply {
            // Show about three and a half lines, scaled to the current text size.
            maxHeight = (lineHeight * 3.5f).toInt() + compoundPaddingTop + compoundPaddingBottom
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> if (view.canScrollVertically(1) || view.canScrollVertically(-1)) {
                        view.parent.requestDisallowInterceptTouchEvent(true)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        view.parent.requestDisallowInterceptTouchEvent(false)
                }
                false
            }
        }
        binding.switchTranscriptRemoval.isChecked = prefs.transcriptRemovalEnabled
        binding.switchTranscriptRemoval.setOnCheckedChangeListener { _, enabled ->
            prefs.transcriptRemovalEnabled = enabled
        }
        binding.etTranscriptRemovals.setText(prefs.transcriptRemovalWords.joinToString("\n"))
        binding.btnSaveTranscriptRemovals.setOnClickListener {
            val lines = binding.etTranscriptRemovals.text.toString().lines().filter { it.isNotBlank() }
            if (lines.size > TranscriptFilter.MAX_ENTRIES || lines.any {
                    TranscriptFilter.normalizedEntries(listOf(it)).isEmpty()
                }) {
                binding.layoutTranscriptRemovals.error = getString(R.string.transcript_removal_error)
            } else {
                binding.layoutTranscriptRemovals.error = null
                prefs.transcriptRemovalWords = TranscriptFilter.normalizedEntries(lines)
                binding.etTranscriptRemovals.setText(prefs.transcriptRemovalWords.joinToString("\n"))
                Toast.makeText(requireContext(), R.string.transcript_removal_saved, Toast.LENGTH_SHORT).show()
            }
        }
        binding.btnResetTranscriptRemovals.setOnClickListener {
            prefs.transcriptRemovalWords = AppPreferences.DEFAULT_TRANSCRIPT_REMOVALS
            binding.etTranscriptRemovals.setText(prefs.transcriptRemovalWords.joinToString("\n"))
            binding.layoutTranscriptRemovals.error = null
        }
    }

    private fun setupTranscriptFormattingControls() {
        binding.switchStaticNumericCorrections.isChecked = prefs.staticNumericCorrectionsEnabled
        binding.sliderPolishingTemperature.value = prefs.transcriptPolishingTemperature
        updatePolishingTemperatureLabel()
        binding.sliderPolishingMinimumWords.value = prefs.transcriptPolishingMinimumWords.toFloat()
        binding.switchPolishingAutoNumberSequences.isChecked = prefs.transcriptPolishingAutoNumberSequences
        updatePolishingMinimumWordsLabel()

        binding.switchStaticNumericCorrections.setOnCheckedChangeListener { _, enabled ->
            prefs.staticNumericCorrectionsEnabled = enabled
        }
        binding.sliderPolishingTemperature.addOnChangeListener { _, value, fromUser ->
            if (fromUser) prefs.transcriptPolishingTemperature = value
            updatePolishingTemperatureLabel()
        }
        binding.sliderPolishingMinimumWords.addOnChangeListener { _, value, fromUser ->
            if (fromUser) prefs.transcriptPolishingMinimumWords = value.toInt()
            updatePolishingMinimumWordsLabel()
        }
        binding.switchPolishingAutoNumberSequences.setOnCheckedChangeListener { _, enabled ->
            prefs.transcriptPolishingAutoNumberSequences = enabled
        }
    }

    private fun updatePolishingTemperatureLabel() {
        binding.tvPolishingTemperature.text = getString(
            R.string.polishing_temperature_value,
            binding.sliderPolishingTemperature.value
        )
    }

    private fun updatePolishingMinimumWordsLabel() {
        binding.tvPolishingMinimumWords.text = getString(
            R.string.polishing_minimum_words_value,
            binding.sliderPolishingMinimumWords.value.toInt()
        )
    }

    private fun currentConfiguration(): FormConfiguration? {
        val endpoint = binding.etPolishingEndpoint.text?.toString()?.trim().orEmpty()
        val model = binding.etPolishingModel.text?.toString()?.trim().orEmpty()
        val systemPrompt = binding.etPolishingPrompt.text?.toString().orEmpty()
        val isHttpProvider = prefs.transcriptPolishingProvider == TranscriptPolishingProvider.HTTP_ENDPOINT
        binding.tilPolishingEndpoint.error =
            if (isHttpProvider) TranscriptPolisher.validateBaseUrl(endpoint) else null
        binding.tilPolishingModel.error =
            if (isHttpProvider) TranscriptPolisher.validateModel(model) else null
        binding.tilPolishingPrompt.error = TranscriptPolisher.validateSystemPrompt(systemPrompt)
        if (binding.tilPolishingEndpoint.error != null || binding.tilPolishingModel.error != null ||
            binding.tilPolishingPrompt.error != null) {
            setStatus(getString(R.string.polishing_invalid_config), isError = true)
            return null
        }
        return FormConfiguration(endpoint, model)
    }

    private fun autoSaveConfiguration() {
        val endpoint = binding.etPolishingEndpoint.text?.toString()?.trim().orEmpty()
        val model = binding.etPolishingModel.text?.toString()?.trim().orEmpty()
        val prompt = binding.etPolishingPrompt.text?.toString().orEmpty()
        if (TranscriptPolisher.validateBaseUrl(endpoint) == null) {
            prefs.transcriptPolishingEndpoint = endpoint
        }
        if (TranscriptPolisher.validateModel(model) == null) {
            prefs.transcriptPolishingModel = model
        }
        if (TranscriptPolisher.validateSystemPrompt(prompt) == null) {
            prefs.customTranscriptPolishingSystemPrompt = prompt
                .takeUnless { it == TranscriptPolisher.SYSTEM_PROMPT }
        }
        if (currentConfiguration() != null) {
            setStatus(getString(R.string.polishing_auto_saved), isError = false)
        }
    }

    private fun testConnection() {
        val configuration = currentConfiguration() ?: return
        binding.btnTestPolishing.isEnabled = false
        setStatus(getString(R.string.polishing_testing), isError = false)
        viewLifecycleOwner.lifecycleScope.launch {
            val error = polisher.testConnection(configuration.endpoint, configuration.model)
            val currentBinding = _binding ?: return@launch
            currentBinding.btnTestPolishing.isEnabled = true
            if (error == null) {
                setStatus(getString(R.string.polishing_test_success), isError = false)
            } else {
                setStatus(error, isError = true)
            }
        }
    }

    private fun setStatus(message: String, isError: Boolean) {
        val currentBinding = _binding ?: return
        currentBinding.tvPolishingStatus.text = message
        val color = if (isError) R.color.warning else R.color.success
        currentBinding.tvPolishingStatus.setTextColor(ContextCompat.getColor(requireContext(), color))
    }

    override fun onDestroyView() {
        availabilityCheckJob?.cancel()
        availabilityCheckJob = null
        modelDownloadJob?.cancel()
        modelDownloadJob = null
        super.onDestroyView()
        _binding = null
    }
}
