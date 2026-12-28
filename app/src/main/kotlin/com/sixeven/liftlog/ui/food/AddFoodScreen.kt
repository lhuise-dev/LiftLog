package com.sixeven.liftlog.ui.food

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.sixeven.liftlog.ui.components.LiftCard
import com.sixeven.liftlog.ui.components.LiftTopBar
import com.sixeven.liftlog.ui.components.SecondaryButton

@Composable
fun AddFoodScreen(onBack: () -> Unit, viewModel: AddFoodViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var showQuickAdd by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.added) { if (state.added) onBack() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    fun scan() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
            .build()
        GmsBarcodeScanning.getClient(context, options).startScan()
            .addOnSuccessListener { barcode -> barcode.rawValue?.let(viewModel::onBarcode) }
            .addOnFailureListener { error ->
                val cancelled = (error as? MlKitException)?.errorCode == MlKitException.CODE_SCANNER_CANCELLED
                if (!cancelled) viewModel.showMessage("The scanner isn't available on this phone right now. Search or use Quick add.")
            }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().imePadding()) {
            LiftTopBar(title = "Add to ${state.meal.title}", onBack = onBack)
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::updateQuery,
                placeholder = { Text("Search foods, e.g. adobo") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateQuery("") }) { Icon(Icons.Filled.Close, contentDescription = "Clear") }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    focus.clearFocus()
                    viewModel.searchOnline()
                }),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Scan barcode", onClick = ::scan, icon = Icons.Filled.QrCodeScanner, modifier = Modifier.weight(1f))
                SecondaryButton("Quick add", onClick = { showQuickAdd = true }, icon = Icons.Filled.Bolt, modifier = Modifier.weight(1f))
            }
            val recent = viewModel.matchingRecent(state)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (recent.isNotEmpty()) {
                    item { ListHeader("Recent") }
                    items(recent, key = { "recent-" + it.key }) { food -> FoodRow(food, onClick = { viewModel.select(food) }) }
                }
                if (state.query.isNotBlank()) {
                    item { OnlineSection(state, viewModel::searchOnline) }
                    items(state.online, key = { "online-" + it.key }) { food -> FoodRow(food, onClick = { viewModel.select(food) }) }
                }
                if (state.local.isNotEmpty()) {
                    item { ListHeader(if (state.query.isBlank()) "Common foods" else "From LiftLog's list") }
                    items(state.local, key = { "local-" + it.key }) { food -> FoodRow(food, onClick = { viewModel.select(food) }) }
                } else if (recent.isEmpty() && state.online.isEmpty()) {
                    item {
                        Text(
                            "No match in LiftLog's list. Search online, or use Quick add.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(12.dp))
    }

    state.selected?.let { food ->
        ServingSheet(
            food = food,
            initialServings = 1.0,
            initialMeal = state.meal,
            confirmLabel = "Add",
            onConfirm = { servings, meal -> viewModel.add(food, servings, meal) },
            onDismiss = { viewModel.select(null) }
        )
    }
    if (showQuickAdd) {
        QuickAddSheet(
            initialMeal = state.meal,
            onAdd = { food, meal ->
                showQuickAdd = false
                viewModel.add(food, 1.0, meal)
            },
            onDismiss = { showQuickAdd = false }
        )
    }
}

@Composable
private fun ListHeader(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 12.dp, top = 14.dp, bottom = 4.dp)
    )
}

/** The online search row: a button, then a spinner, results count or an error. */
@Composable
private fun OnlineSection(state: AddFoodUiState, onSearch: () -> Unit) {
    when (state.onlineStatus) {
        OnlineStatus.IDLE -> LiftCard(onClick = onSearch, modifier = Modifier.padding(top = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.TravelExplore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Search packaged foods for \"${state.query.trim()}\"", style = MaterialTheme.typography.titleSmall)
                    Text("From Open Food Facts. Needs internet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        OnlineStatus.LOADING -> Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.5.dp)
        }
        OnlineStatus.DONE -> ListHeader(if (state.online.isEmpty()) "No packaged foods found" else "Packaged foods")
        OnlineStatus.FAILED -> LiftCard(onClick = onSearch, modifier = Modifier.padding(top = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Couldn't reach Open Food Facts", style = MaterialTheme.typography.titleSmall)
                    Text("Check your connection and tap to try again.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    Spacer(Modifier.height(2.dp))
}
