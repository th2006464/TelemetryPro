package com.telemetrypro.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.telemetrypro.app.ui.theme.AppSurface
import com.telemetrypro.app.ui.theme.Caption
import com.telemetrypro.app.ui.theme.DataLg
import com.telemetrypro.app.ui.theme.DataMd
import com.telemetrypro.app.ui.theme.DataXs
import com.telemetrypro.app.ui.theme.TextPrimary
import com.telemetrypro.app.ui.theme.TextSecondary

/**
 * Instrument data card: caption label, monospace value with inline
 * unit, optional second line and footnote.
 */
@Composable
fun DataCard(
    label: String,
    value: String,
    unit: String = "",
    secondaryValue: String = "",
    secondaryUnit: String = "",
    footnote: String = "",
    modifier: Modifier = Modifier,
    valueColor: Color = TextPrimary,
    compact: Boolean = false
) {
    Column(
        modifier = modifier
            .background(AppSurface, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(label, style = Caption, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        val valueStyle = if (compact) DataMd else DataLg
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = valueStyle, color = valueColor)
            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(5.dp))
                Text(unit, style = Caption, color = TextSecondary, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
        if (secondaryValue.isNotEmpty()) {
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 2.dp)) {
                Text(secondaryValue, style = valueStyle, color = valueColor)
                if (secondaryUnit.isNotEmpty()) {
                    Spacer(Modifier.width(5.dp))
                    Text(secondaryUnit, style = Caption, color = TextSecondary, modifier = Modifier.padding(bottom = 3.dp))
                }
            }
        }
        if (footnote.isNotEmpty()) {
            Text(footnote, style = DataXs, color = TextSecondary, modifier = Modifier.padding(top = 6.dp))
        }
    }
}
