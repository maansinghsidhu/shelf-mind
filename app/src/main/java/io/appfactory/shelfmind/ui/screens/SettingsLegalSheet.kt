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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.appfactory.shelfmind.BuildConfig
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.platform.DistributionInfo
import io.appfactory.shelfmind.ui.theme.hintItalic

enum class SettingsLegalSheet {
    PRIVACY_POLICY,
    TERMS_OF_SERVICE,
    OPEN_SOURCE_LICENSES,
}

@Composable
fun SettingsLegalSheetContent(sheet: SettingsLegalSheet, engineName: String, onDismiss: () -> Unit) {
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
            Text(stringResource(R.string.action_done))
        }
    }
}

@Composable
private fun PrivacyPolicyBody() {
    Text(stringResource(R.string.legal_privacy_title), style = MaterialTheme.typography.headlineMedium)
    Text(
        stringResource(R.string.legal_privacy_effective_format, BuildConfig.VERSION_NAME, DistributionInfo.CHANNEL),
        style = MaterialTheme.typography.hintItalic,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(stringResource(R.string.legal_privacy_sec1), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.legal_privacy_sec2), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.legal_privacy_sec3), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.legal_privacy_sec4), style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun TermsOfServiceBody() {
    Text(stringResource(R.string.legal_terms_title), style = MaterialTheme.typography.headlineMedium)
    Text(
        stringResource(R.string.legal_terms_subtitle),
        style = MaterialTheme.typography.hintItalic,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(stringResource(R.string.legal_terms_sec1), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.legal_terms_sec2), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.legal_terms_sec3), style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun OpenSourceLicensesBody(engineName: String) {
    Text(stringResource(R.string.legal_licenses_title), style = MaterialTheme.typography.headlineMedium)
    Text(
        stringResource(R.string.legal_licenses_subtitle_format, BuildConfig.VERSION_NAME, DistributionInfo.CHANNEL),
        style = MaterialTheme.typography.hintItalic,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        stringResource(R.string.legal_licenses_body_format, engineName),
        style = MaterialTheme.typography.bodyMedium,
    )
}
