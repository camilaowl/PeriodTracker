package com.ca.periodtracker.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.annotation.DrawableRes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun InfoCard(title: String, value: String, @DrawableRes icon: Int? = null, onClick: (() -> Unit)? = null) {
    Card(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).background(Color(0xFFE0F5F3), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                if (icon != null) Icon(painterResource(icon), contentDescription = null, tint = Color(0xFF0AA3A2), modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, color = Color(0xFF132F50), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(value, color = Color(0xFF66768B), style = MaterialTheme.typography.bodyMedium)
            }
            if (onClick != null) { Spacer(Modifier.weight(1f)); Text("›", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF66768B)) }
        }
    }
}
