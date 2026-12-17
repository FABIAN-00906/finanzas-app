package com.fabianmarin.finanzas.ui.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.CategoryUsage
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.ui.AppViewModelProvider
import com.fabianmarin.finanzas.ui.components.CategoryAvatar
import com.fabianmarin.finanzas.ui.components.CategoryIcons
import com.fabianmarin.finanzas.ui.theme.CategoryPalette

/** Administración de categorías: crear, editar, ocultar y borrar las que no se usan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    onBack: () -> Unit,
    viewModel: CategoriesViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val type by viewModel.type.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<CategoryUsage?>(null) }
    var creating by remember { mutableStateOf(false) }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Categorías") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
                actions = {
                    IconButton(onClick = { creating = true }) { Icon(Icons.Filled.Add, contentDescription = "Nueva categoría") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(16.dp)) {
                    listOf(TransactionType.EXPENSE to "Gastos", TransactionType.INCOME to "Ingresos").forEachIndexed { index, (option, label) ->
                        SegmentedButton(
                            selected = type == option,
                            onClick = { viewModel.setType(option) },
                            shape = SegmentedButtonDefaults.itemShape(index, 2),
                        ) { Text(label) }
                    }
                }
            }
            items(categories, key = { it.category.id }) { usage ->
                CategoryRow(
                    usage = usage,
                    onClick = { editing = usage },
                    onToggleHidden = { viewModel.setHidden(usage, !usage.category.hidden) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    if (creating || editing != null) {
        CategorySheet(
            initial = editing,
            onDismiss = {
                creating = false
                editing = null
            },
            onSave = { name, icon, color ->
                viewModel.save(editing?.category?.id, name, icon, color).also { saved ->
                    if (saved) {
                        creating = false
                        editing = null
                    }
                }
            },
            onDelete = { usage ->
                viewModel.delete(usage)
                editing = null
            },
        )
    }
}

@Composable
private fun CategoryRow(
    usage: CategoryUsage,
    onClick: () -> Unit,
    onToggleHidden: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hidden = usage.category.hidden
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryAvatar(usage.category, modifier = Modifier.alpha(if (hidden) 0.4f else 1f))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(usage.category.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                when {
                    hidden -> "Oculta"
                    usage.usageCount == 1 -> "1 movimiento"
                    else -> "${usage.usageCount} movimientos"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onToggleHidden) {
            Icon(
                if (hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = if (hidden) "Mostrar ${usage.category.name}" else "Ocultar ${usage.category.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CategorySheet(
    initial: CategoryUsage?,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, color: Long) -> Boolean,
    onDelete: (CategoryUsage) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.category?.name.orEmpty()) }
    var iconKey by remember { mutableStateOf(initial?.category?.iconKey ?: CategoryIcons.keys.first()) }
    var color by remember { mutableStateOf(initial?.category?.color ?: CategoryPalette.first()) }
    var error by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryAvatar(Category(0, name, iconKey, color, TransactionType.EXPENSE), size = 52.dp)
                Spacer(Modifier.width(14.dp))
                Text(if (initial == null) "Nueva categoría" else "Editar categoría", style = MaterialTheme.typography.titleLarge)
            }
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(24)
                    error = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nombre") },
                isError = error,
                supportingText = if (error) ({ Text("Escribe un nombre") }) else null,
                singleLine = true,
                shape = MaterialTheme.shapes.large,
            )
            Text("Ícono", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryIcons.keys.forEach { key ->
                    val selected = key == iconKey
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (selected) Color(color).copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(2.dp, if (selected) Color(color) else Color.Transparent, CircleShape)
                            .clickable { iconKey = key },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            CategoryIcons.forKey(key),
                            contentDescription = key,
                            tint = if (selected) Color(color) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            Text("Color", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CategoryPalette.forEach { option ->
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(option))
                            .clickable { color = option },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (option == color) Icon(Icons.Filled.Check, contentDescription = "Color elegido", tint = Color.White)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (initial != null && initial.canDelete) {
                    OutlinedButton(onClick = { onDelete(initial) }, modifier = Modifier.weight(1f).height(52.dp)) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = { if (!onSave(name, iconKey, color)) error = true },
                    modifier = Modifier.weight(1f).height(52.dp),
                ) { Text("Guardar") }
            }
        }
    }
}
