package io.appfactory.shelfmind.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.domain.model.StorageZone

@Composable
fun ZoneChips(
    selected: StorageZone?,
    onSelect: (StorageZone?) -> Unit,
    includeAll: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (includeAll) {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.zone_all)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
        StorageZone.entries.forEach { zone ->
            FilterChip(
                selected = selected == zone,
                onClick = { onSelect(zone) },
                label = { Text(stringResource(zone.labelRes)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.headlineSmall, modifier = modifier.padding(top = 8.dp))
}
