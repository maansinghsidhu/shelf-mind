package io.appfactory.shelfmind.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.appfactory.shelfmind.BuildConfig
import io.appfactory.shelfmind.platform.DistributionInfo
import io.appfactory.shelfmind.ui.theme.hintItalic

enum class SettingsLegalSheet {
    PRIVACY_POLICY,
    TERMS_OF_SERVICE,
    OPEN_SOURCE_LICENSES,
}

@Composable
fun SettingsLegalSheetContent(
    sheet: SettingsLegalSheet,
    engineName: String,
    onDismiss: () -> Unit,
) {
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (sheet) {
            SettingsLegalSheet.PRIVACY_POLICY -> PrivacyPolicyBody()
            SettingsLegalSheet.TERMS_OF_SERVICE -> TermsOfServiceBody()
            SettingsLegalSheet.OPEN_SOURCE_LICENSES -> OpenSourceLicensesBody(engineName = engineName)
        }
        Spacer(Modifier.heightIn(min = 4.dp))
        Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Done")
        }
    }
}

@Composable
private fun PrivacyPolicyBody() {
    Text("Privacy Policy", style = MaterialTheme.typography.headlineMedium)
    Text(
        "Effective for ShelfMind ${BuildConfig.VERSION_NAME} (${DistributionInfo.CHANNEL})",
        style = MaterialTheme.typography.hintItalic,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        "1. Local-First Pantry Data\n" +
            "Your pantry items, expiry dates, restock list, learned barcodes, and preferences are stored " +
            "locally on your device. Camera frames, barcode scans, and expiry OCR run strictly on-device " +
            "and are never uploaded to third-party servers.",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        "2. Zero Ads & Zero Trackers\n" +
            "ShelfMind contains zero advertising SDKs, zero cross-app tracking, and zero data brokers. " +
            "The open-source FOSS edition removes all internet permissions entirely.",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        "3. Optional Cloud Sync (Google Play Edition)\n" +
            "If you choose to sign in with Google or email in the Google Play build, your account " +
            "authenticates through ShelfMind's isolated Identity Platform tenant (shelf-mind-vovp2) and " +
            "backs up snapshots strictly to ShelfMind's dedicated database (shelf-mind). Only your " +
            "signed-in account can read or write your records.",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        "4. Export & Permanent Account Deletion\n" +
            "You can export all data as JSON or CSV anytime in Settings. If you have a cloud account, " +
            "you can permanently delete your cloud backups and authentication account directly from " +
            "Settings → Account & Cloud Backup → Delete account.",
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun TermsOfServiceBody() {
    Text("Terms of Service", style = MaterialTheme.typography.headlineMedium)
    Text(
        "ShelfMind — Pantry & Expiry Companion",
        style = MaterialTheme.typography.hintItalic,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        "1. Kitchen Guidance & Food Safety\n" +
            "ShelfMind provides shelf-life estimates, FIFO sorting, OCR date extraction, and local meal " +
            "suggestions as organizational aids only. Always inspect food visually and by smell, and follow " +
            "official food safety guidelines before consuming perishable items.",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        "2. Your Ownership & Open Source\n" +
            "ShelfMind is open-source software licensed under the Apache License, Version 2.0. You retain " +
            "full ownership of your pantry data and may export or delete it at any time.",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        "3. Optional Plans & Cloud Services\n" +
            "Core tracking remains free with zero item caps. Optional Pro upgrades and cloud backup, when " +
            "enabled on Google Play, are governed by Google Play billing and refund policies.",
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun OpenSourceLicensesBody(engineName: String) {
    Text("Open-Source Licenses", style = MaterialTheme.typography.headlineMedium)
    Text(
        "ShelfMind ${BuildConfig.VERSION_NAME} · ${DistributionInfo.CHANNEL}",
        style = MaterialTheme.typography.hintItalic,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        "• ShelfMind Application Source — Apache License 2.0\n" +
            "• Jetpack Compose, Material 3, Room, DataStore, Glance, CameraX & WorkManager — Apache 2.0\n" +
            "• Kotlin Coroutines & kotlinx.serialization — Apache 2.0\n" +
            "• Active Vision Engine: $engineName\n" +
            "• FOSS OCR & Barcodes: Tesseract4Android & ZXing Core — Apache 2.0\n" +
            "• Typography: Newsreader & Atkinson Hyperlegible — SIL Open Font License (OFL 1.1)",
        style = MaterialTheme.typography.bodyMedium,
    )
}
