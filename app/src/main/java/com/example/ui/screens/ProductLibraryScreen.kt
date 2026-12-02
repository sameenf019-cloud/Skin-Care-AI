package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.IngredientGlossary
import com.example.model.SkincareProduct
import com.example.ui.components.BotanicalCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AlertRoseSoft
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningSoft
import com.example.ui.theme.SageGreenDeep
import com.example.ui.theme.SageGreenMist
import com.example.ui.theme.SageGreenSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductLibraryScreen(
    products: List<SkincareProduct>,
    onBack: () -> Unit,
    onSaveProduct: (SkincareProduct) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onAskAiAboutProduct: (SkincareProduct) -> Unit
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var detailProduct by remember { mutableStateOf<SkincareProduct?>(null) }
    var editingProduct by remember { mutableStateOf<SkincareProduct?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }

    val categories = listOf("All", "Cleanser", "Toner", "Serum", "Moisturizer", "Sunscreen", "Treatment", "Other")
    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        products.filter { prod ->
            val matchesCat = selectedCategory == "All" || prod.category.equals(selectedCategory, ignoreCase = true)
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                prod.name.lowercase().contains(q) ||
                prod.brand.lowercase().contains(q) ||
                prod.ingredients.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }

    if (detailProduct != null) {
        ProductDetailsView(
            product = detailProduct!!,
            onBack = { detailProduct = null },
            onEdit = {
                editingProduct = detailProduct
                detailProduct = null
                showEditorSheet = true
            },
            onDelete = {
                val id = detailProduct!!.id
                detailProduct = null
                onDeleteProduct(id)
            },
            onAskAi = { onAskAiAboutProduct(detailProduct!!) }
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Product Library", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("products_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingProduct = SkincareProduct(
                        dateStarted = DateUtils.todayIso(),
                        expirationDate = DateUtils.monthsFromNowIso(6)
                    )
                    showEditorSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_product_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add product")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        label = { Text("Search name, brand, or ingredient") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("product_search_input"),
                        shape = RoundedCornerShape(16.dp)
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }

                if (filteredProducts.isEmpty()) {
                    item {
                        BotanicalCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Inventory2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text("No matching products", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Add your skincare items manually to track ingredients, usage notes, and expiration reminders.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredProducts, key = { it.id }) { prod ->
                        val daysLeft = DateUtils.daysUntil(prod.expirationDate)
                        BotanicalCard(
                            onClick = { detailProduct = prod },
                            modifier = Modifier.testTag("product_card_${prod.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(text = prod.category)
                                    if (prod.demoItem) {
                                        StatusPill(
                                            text = "Demo",
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                                if (daysLeft != null && daysLeft <= 30L) {
                                    StatusPill(
                                        text = if (daysLeft < 0L) "Expired" else "Expires in ${daysLeft}d",
                                        containerColor = if (daysLeft < 0L) AlertRoseSoft else AmberWarningSoft,
                                        contentColor = if (daysLeft < 0L) AlertRose else AmberWarning
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(prod.name, style = MaterialTheme.typography.titleMedium)
                            if (prod.brand.isNotBlank()) {
                                Text(
                                    text = prod.brand,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (prod.expirationDate.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Started: ${DateUtils.formatDisplayDate(prod.dateStarted)} • Expires: ${DateUtils.formatDisplayDate(prod.expirationDate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showEditorSheet && editingProduct != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showEditorSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ProductEditorSheet(
                initialProduct = editingProduct!!,
                onDismiss = { showEditorSheet = false },
                onSave = { updated ->
                    onSaveProduct(updated)
                    showEditorSheet = false
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductDetailsView(
    product: SkincareProduct,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAskAi: () -> Unit
) {
    BackHandler(onBack = onBack)
    val matchedIngredients = remember(product.ingredients) {
        IngredientGlossary.findMatches(product.ingredients)
    }
    val daysLeft = DateUtils.daysUntil(product.expirationDate)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Product Details", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to library")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit product")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete product")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BotanicalCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(text = product.category)
                        if (daysLeft != null && daysLeft <= 30L) {
                            StatusPill(
                                text = if (daysLeft < 0L) "Expired" else "Expires in ${daysLeft}d",
                                containerColor = if (daysLeft < 0L) AlertRoseSoft else AmberWarningSoft,
                                contentColor = if (daysLeft < 0L) AlertRose else AmberWarning
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(product.name, style = MaterialTheme.typography.headlineSmall)
                    if (product.brand.isNotBlank()) {
                        Text(
                            text = product.brand,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Date Started: ${DateUtils.formatDisplayDate(product.dateStarted)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Expiration Date: ${DateUtils.formatDisplayDate(product.expirationDate)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                BotanicalCard {
                    Text("Usage Instructions", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = product.usageInstructions.ifBlank { "No usage instructions saved yet." },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (product.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Personal Notes", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(product.notes, style = MaterialTheme.typography.bodySmall)
                    }
                }

                BotanicalCard {
                    Text("Entered Ingredient List", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = product.ingredients.ifBlank { "No ingredients entered. Edit this product to paste the label ingredient list." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (matchedIngredients.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Key Ingredient Insights", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        matchedIngredients.forEach { guide ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SageGreenMist,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "${guide.name} • ${guide.role}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SageGreenDeep,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(guide.explanation, style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Tip: ${guide.caution}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onAskAi,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("ask_ai_explain_product_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ask Gemini AI to Explain Ingredients")
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductEditorSheet(
    initialProduct: SkincareProduct,
    onDismiss: () -> Unit,
    onSave: (SkincareProduct) -> Unit
) {
    val categories = listOf("Cleanser", "Toner", "Serum", "Moisturizer", "Sunscreen", "Treatment", "Other")
    var name by remember { mutableStateOf(initialProduct.name) }
    var brand by remember { mutableStateOf(initialProduct.brand) }
    var category by remember { mutableStateOf(initialProduct.category.ifBlank { "Cleanser" }) }
    var ingredients by remember { mutableStateOf(initialProduct.ingredients) }
    var usage by remember { mutableStateOf(initialProduct.usageInstructions) }
    var dateStarted by remember { mutableStateOf(initialProduct.dateStarted) }
    var expirationDate by remember { mutableStateOf(initialProduct.expirationDate) }
    var notes by remember { mutableStateOf(initialProduct.notes) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (initialProduct.id.isBlank()) "Add Skincare Product" else "Edit Product",
            style = MaterialTheme.typography.headlineSmall
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it; errorMsg = null },
            label = { Text("Product Name *") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("product_name_input")
        )
        OutlinedTextField(
            value = brand,
            onValueChange = { brand = it },
            label = { Text("Brand") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text("Category", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat) }
                )
            }
        }
        OutlinedTextField(
            value = ingredients,
            onValueChange = { ingredients = it },
            label = { Text("Ingredient List (from label)") },
            placeholder = { Text("e.g., Water, Glycerin, Niacinamide, Ceramide NP") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = usage,
            onValueChange = { usage = it },
            label = { Text("Usage Instructions") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = dateStarted,
                onValueChange = { dateStarted = it; errorMsg = null },
                label = { Text("Started (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = expirationDate,
                onValueChange = { expirationDate = it; errorMsg = null },
                label = { Text("Expires (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Personal Notes") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        if (!errorMsg.isNullOrBlank()) {
            Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    if (name.isBlank()) {
                        errorMsg = "Product name is required."
                        return@Button
                    }
                    if (!DateUtils.isValidIsoDate(dateStarted) || !DateUtils.isValidIsoDate(expirationDate)) {
                        errorMsg = "Use YYYY-MM-DD format for dates (or leave blank)."
                        return@Button
                    }
                    onSave(
                        initialProduct.copy(
                            name = name.trim(),
                            brand = brand.trim(),
                            category = category,
                            ingredients = ingredients.trim(),
                            usageInstructions = usage.trim(),
                            dateStarted = dateStarted.trim(),
                            expirationDate = expirationDate.trim(),
                            notes = notes.trim()
                        )
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_product_button")
            ) {
                Text("Save Product")
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}
