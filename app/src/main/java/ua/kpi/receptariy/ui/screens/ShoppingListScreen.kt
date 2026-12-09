package ua.kpi.receptariy.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import ua.kpi.receptariy.R
import ua.kpi.receptariy.data.domain.PortionScaler
import ua.kpi.receptariy.data.domain.RecipeValidator
import ua.kpi.receptariy.data.model.ShoppingItem
import ua.kpi.receptariy.ui.components.EmptyStatePanel
import ua.kpi.receptariy.ui.components.ReceptariyTextField
import ua.kpi.receptariy.ui.components.VectorIcon

/** Екран керування списком покупок із групуванням продуктів за категоріями. */
@Composable
fun ShoppingListScreen(
    items: List<ShoppingItem>,
    onBack: () -> Unit,
    onAddManualItem: (name: String, amount: Double, unit: String) -> Unit,
    onToggleItem: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearChecked: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("шт") }
    var error by remember { mutableStateOf<String?>(null) }

    val grouped = remember(items) { items.groupBy { it.group } }
    val checkedCount = items.count { it.isChecked }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    VectorIcon(R.drawable.ic_back, null, size = 18.dp, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Назад", color = MaterialTheme.colorScheme.primary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (checkedCount > 0) {
                        TextButton(onClick = onClearChecked) {
                            Text("Очистити ($checkedCount)", color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    if (items.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val text = buildString {
                                    appendLine("Список покупок — Рецептарій")
                                    items.filterNot { it.isChecked }.forEach { item ->
                                        appendLine("- ${item.name}: ${PortionScaler.formatAmount(item.amount)} ${item.unit}")
                                    }
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                runCatching { context.startActivity(Intent.createChooser(intent, "Поділитися списком")) }
                            }
                        ) {
                            VectorIcon(R.drawable.ic_share, "Поділитися", size = 19.dp, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Додати продукт вручну",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ReceptariyTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            error = null
                        },
                        label = "Назва продукту",
                        isError = error != null,
                        supportingText = error
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReceptariyTextField(
                            value = amount,
                            onValueChange = { amount = it },
                            label = "Кількість",
                            modifier = Modifier.weight(1f)
                        )
                        ReceptariyTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = "Одиниця",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val validation = RecipeValidator.validateShoppingItem(name)
                            if (!validation.isValid) {
                                error = validation.errorMessage
                                return@Button
                            }
                            onAddManualItem(
                                name,
                                amount.replace(",", ".").toDoubleOrNull() ?: 1.0,
                                unit
                            )
                            name = ""
                            amount = "1"
                        },
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VectorIcon(R.drawable.ic_plus, null, size = 16.dp, tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Додати до списку")
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item {
                EmptyStatePanel(
                    iconRes = R.drawable.ic_shopping_bag,
                    title = "Список покупок порожній",
                    description = "Додайте відсутні інгредієнти з будь-якого рецепта або заповніть форму вище."
                )
            }
        } else {
            grouped.forEach { (group, groupItems) ->
                item(key = "header-${group.name}") {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(groupItems, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleItem(item.id) },
                        shape = MaterialTheme.shapes.small,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.isChecked,
                                onCheckedChange = { onToggleItem(item.id) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (item.isChecked) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    textDecoration = if (item.isChecked) TextDecoration.LineThrough else null
                                )
                                if (item.recipeTitle.isNotBlank()) {
                                    Text(
                                        text = item.recipeTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "${PortionScaler.formatAmount(item.amount)} ${item.unit}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(onClick = { onRemoveItem(item.id) }) {
                                VectorIcon(R.drawable.ic_close, "Видалити", size = 16.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
