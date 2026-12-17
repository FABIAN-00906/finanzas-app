package com.fabianmarin.finanzas.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.domain.accounts.Account

/** Selector de cuenta. Solo se muestra cuando hay más de una cuenta para no estorbar. */
@Composable
fun AccountChips(
    accounts: List<Account>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    if (accounts.size < 2) return
    val selected = selectedId ?: accounts.first().id
    LazyRow(modifier = modifier, contentPadding = contentPadding, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(accounts, key = { it.id }) { account ->
            FilterChip(
                selected = account.id == selected,
                onClick = { onSelect(account.id) },
                label = { Text(account.name) },
                leadingIcon = {
                    Icon(
                        CategoryIcons.forKey(account.iconKey),
                        contentDescription = null,
                        tint = Color(account.color),
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }
    }
}
