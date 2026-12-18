package pro.jayeshseth.dynamic.api

/**
 * ================================================================================================
 * FeatureState: The exhaustive state machine for a dynamic feature on the client device.
 * ================================================================================================
 *
 * This sealed hierarchy represents every phase of a dynamic feature's lifecycle.
 * The Compose UI observes this state to render the appropriate UI:
 *
 * 1. [NotInstalled] -> Shows feature card with download size badge ("12.4 MB") and "Download" button.
 * 2. [Downloading]  -> Shows in-place progress bar with percentage, download speed, and Cancel button.
 * 3. [Verifying]    -> Shows cryptographic verification spinner ("Verifying digital signature...").
 * 4. [Installed]    -> Renders the live Composable UI seamlessly via [DynamicFeaturePlugin.Content].
 * 5. [Revoked]      -> Displays security blocked banner; local bytecode has been permanently shredded.
 * 6. [Error]        -> Shows failure reason with a "Retry" button.
 */
sealed class FeatureState {
    /**
     * Feature is not present on disk. Ready for on-demand download.
     */
    data class NotInstalled(val manifest: FeatureManifest) : FeatureState()

    /**
     * Actively streaming chunks from the CDN.
     *
     * @param manifest Feature metadata.
     * @param progress Normalized float progress from 0.0f to 1.0f.
     * @param bytesDownloaded Total bytes downloaded so far.
     * @param totalBytes Total file size in bytes (-1 if unknown / chunked).
     */
    data class Downloading(
        val manifest: FeatureManifest,
        val progress: Float,
        val bytesDownloaded: Long,
        val totalBytes: Long
    ) : FeatureState() {
        /** Formatted percentage integer from 0 to 100 */
        val percentage: Int get() = (progress * 100).toInt().coerceIn(0, 100)
    }

    /**
     * Download completed. Running Ed25519 asymmetric signature verification,
     * anti-rollback validation, and SHA-256 integrity checks.
     */
    data class Verifying(val manifest: FeatureManifest) : FeatureState()

    /**
     * Cryptographically verified and loaded into runtime memory.
     *
     * @param plugin The active plugin instance ready to render Compose UI.
     */
    data class Installed(val plugin: DynamicFeaturePlugin) : FeatureState()

    /**
     * Financial Fraud & Security Kill-Switch State:
     * Triggered by a suspicious user risk score, altered device fingerprint, or server command.
     * The feature has been unmounted, ClassLoader references detached, and disk files deleted.
     *
     * @param featureId The ID of the revoked feature.
     * @param reason Human-readable audit reason (e.g., "FRAUD_RISK_DETECTED", "REMOTE_KILL_SWITCH").
     * @param timestampEpochMs Timestamp when the local purge completed.
     */
    data class Revoked(
        val featureId: String,
        val reason: String,
        val timestampEpochMs: Long
    ) : FeatureState()

    /**
     * Download, verification, or ClassLoader initialization failed.
     *
     * @param featureId The target feature ID.
     * @param message Human-readable error description.
     * @param throwable Underlying exception if available.
     * @param canRetry Whether the user can tap "Retry".
     */
    data class Error(
        val featureId: String,
        val message: String,
        val throwable: Throwable? = null,
        val canRetry: Boolean = true
    ) : FeatureState()
}
