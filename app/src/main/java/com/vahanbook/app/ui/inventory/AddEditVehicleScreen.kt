package com.vahanbook.app.ui.inventory

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vahanbook.app.data.model.Vehicle
import com.vahanbook.app.data.model.VehicleStatus
import com.vahanbook.app.data.model.VehicleType
import com.vahanbook.app.ui.components.MonthYearPickerDialog
import com.vahanbook.app.ui.components.VahanDatePickerDialog
import com.vahanbook.app.ui.theme.VahanBookColors
import com.vahanbook.app.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditVehicleScreen(
    vehicleId: String?,
    inventoryViewModel: InventoryViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by inventoryViewModel.uiState.collectAsState()
    val existingVehicle = remember(vehicleId, uiState.allVehicles) {
        vehicleId?.let { id -> uiState.allVehicles.find { it.id == id } }
    }
    val isEditMode = !vehicleId.isNullOrBlank()

    val snackbarHostState = remember { SnackbarHostState() }

    var initializedForId by rememberSaveable { mutableStateOf<String?>(null) }

    var brand by rememberSaveable { mutableStateOf("") }
    var model by rememberSaveable { mutableStateOf("") }
    var monthYear by rememberSaveable { mutableStateOf("") }
    var vehicleNumber by rememberSaveable { mutableStateOf("") }
    var boughtFrom by rememberSaveable { mutableStateOf("") }
    var buyDateMillis by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }

    var buyPriceInput by rememberSaveable { mutableStateOf("") }
    var repairCostInput by rememberSaveable { mutableStateOf("") }
    var rtoCostInput by rememberSaveable { mutableStateOf("") }
    var transferCostInput by rememberSaveable { mutableStateOf("") }
    var rentCostInput by rememberSaveable { mutableStateOf("") }
    var otherCostInput by rememberSaveable { mutableStateOf("") }

    var status by rememberSaveable { mutableStateOf(VehicleStatus.IN_STOCK) }
    var targetPriceInput by rememberSaveable { mutableStateOf("") }
    var soldDateMillis by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var soldPriceInput by rememberSaveable { mutableStateOf("") }
    var remarks by rememberSaveable { mutableStateOf("") }

    var brandError by remember { mutableStateOf<String?>(null) }
    var modelError by remember { mutableStateOf<String?>(null) }
    var monthYearError by remember { mutableStateOf<String?>(null) }
    var regNumberError by remember { mutableStateOf<String?>(null) }
    var boughtFromError by remember { mutableStateOf<String?>(null) }
    var buyPriceError by remember { mutableStateOf<String?>(null) }
    var soldPriceError by remember { mutableStateOf<String?>(null) }

    var brandDropdownExpanded by remember { mutableStateOf(false) }
    var showMonthYearPicker by remember { mutableStateOf(false) }
    var showBuyDatePicker by remember { mutableStateOf(false) }
    var showSoldDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(existingVehicle?.id) {
        if (existingVehicle != null && initializedForId != existingVehicle.id) {
            brand = existingVehicle.brand
            model = existingVehicle.model
            monthYear = existingVehicle.monthYear
            vehicleNumber = Formatters.sanitizeVehicleNumber(existingVehicle.vehicleNumber)
            boughtFrom = existingVehicle.boughtFrom
            buyDateMillis = if (existingVehicle.buyDate > 0L) {
                existingVehicle.buyDate
            } else {
                System.currentTimeMillis()
            }
            buyPriceInput = formatEditableAmount(existingVehicle.buyPrice)
            repairCostInput = formatEditableOptionalAmount(existingVehicle.repairCost)
            rtoCostInput = formatEditableOptionalAmount(existingVehicle.rtoPaperCost)
            transferCostInput = formatEditableOptionalAmount(existingVehicle.transferCost)
            rentCostInput = formatEditableOptionalAmount(existingVehicle.rentCost)
            otherCostInput = formatEditableOptionalAmount(existingVehicle.otherCost)
            status = existingVehicle.status
            targetPriceInput = formatEditableOptionalAmount(existingVehicle.targetPrice)
            soldDateMillis = existingVehicle.soldDate ?: System.currentTimeMillis()
            soldPriceInput = existingVehicle.soldPrice?.let(::formatEditableAmount).orEmpty()
            remarks = existingVehicle.remarks
            initializedForId = existingVehicle.id
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        val error = uiState.errorMessage
        if (error != null) {
            snackbarHostState.showSnackbar(error)
            inventoryViewModel.clearMessages()
        }
    }

    val filteredBrands = remember(brand, uiState.availableBrands) {
        val query = brand.trim()
        if (query.isEmpty()) {
            uiState.availableBrands
        } else {
            uiState.availableBrands.filter { it.contains(query, ignoreCase = true) }
        }
    }

    val buyPrice = parseAmount(buyPriceInput)
    val repairCost = parseAmount(repairCostInput)
    val rtoCost = parseAmount(rtoCostInput)
    val transferCost = parseAmount(transferCostInput)
    val rentCost = parseAmount(rentCostInput)
    val otherCost = parseAmount(otherCostInput)
    val totalLandedCost = buyPrice + repairCost + rtoCost + transferCost + rentCost + otherCost
    val targetPrice = parseAmount(targetPriceInput)
    val soldPrice = soldPriceInput.trim().toDoubleOrNull()

    val submitForm: () -> Unit = {
        var isValid = true
        if (brand.isBlank()) {
            brandError = "Brand is required"
            isValid = false
        }
        if (model.isBlank()) {
            modelError = "Model is required"
            isValid = false
        }
        if (monthYear.isBlank()) {
            monthYearError = "Select Month-Year"
            isValid = false
        }
        if (vehicleNumber.isBlank()) {
            regNumberError = "Vehicle registration number is required"
            isValid = false
        }
        if (boughtFrom.isBlank()) {
            boughtFromError = "Seller / auction name is required"
            isValid = false
        }
        val parsedBuy = buyPriceInput.trim().toDoubleOrNull()
        if (parsedBuy == null || parsedBuy <= 0.0) {
            buyPriceError = "Enter a valid buy price > 0"
            isValid = false
        }
        val parsedSold = soldPriceInput.trim().toDoubleOrNull()
        if (status == VehicleStatus.SOLD && (parsedSold == null || parsedSold <= 0.0)) {
            soldPriceError = "Enter a valid sold price > 0"
            isValid = false
        }

        if (isValid) {
            val formattedReg = Formatters.sanitizeVehicleNumber(vehicleNumber)
            val payload = Vehicle(
                id = existingVehicle?.id.orEmpty(),
                vehicleType = existingVehicle?.vehicleType ?: VehicleType.TWO_WHEELER,
                brand = brand.trim(),
                model = model.trim(),
                monthYear = monthYear.trim(),
                vehicleNumber = formattedReg,
                buyDate = buyDateMillis,
                boughtFrom = boughtFrom.trim(),
                buyPrice = parsedBuy ?: 0.0,
                repairCost = repairCost,
                rtoPaperCost = rtoCost,
                transferCost = transferCost,
                rentCost = rentCost,
                otherCost = otherCost,
                status = status,
                targetPrice = targetPrice,
                soldDate = if (status == VehicleStatus.SOLD) soldDateMillis else null,
                soldPrice = if (status == VehicleStatus.SOLD) parsedSold else null,
                remarks = remarks.trim(),
                createdAt = existingVehicle?.createdAt ?: 0L,
                updatedAt = existingVehicle?.updatedAt ?: 0L,
                createdBy = existingVehicle?.createdBy.orEmpty(),
                updatedBy = existingVehicle?.updatedBy.orEmpty()
            )
            inventoryViewModel.saveVehicle(payload) {
                onNavigateBack()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(if (isEditMode) "Edit Vehicle" else "Add Vehicle")
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        enabled = !uiState.isSaving
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = submitForm,
                        enabled = !uiState.isSaving
                    ) {
                        Text(
                            text = if (uiState.isSaving) "Saving..." else "Save",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionHeader(number = "1", title = "Vehicle Identity")

            ExposedDropdownMenuBox(
                expanded = brandDropdownExpanded && filteredBrands.isNotEmpty(),
                onExpandedChange = { brandDropdownExpanded = it }
            ) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = {
                        brand = it
                        brandError = null
                        brandDropdownExpanded = true
                    },
                    label = { Text("Brand *") },
                    placeholder = { Text("Select or type custom brand") },
                    supportingText = brandError?.let { err -> { Text(err) } }
                        ?: { Text("Pick from list or type a new brand to save for both partners") },
                    isError = brandError != null,
                    singleLine = true,
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(
                            expanded = brandDropdownExpanded && filteredBrands.isNotEmpty()
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                )

                if (filteredBrands.isNotEmpty()) {
                    ExposedDropdownMenu(
                        expanded = brandDropdownExpanded,
                        onDismissRequest = { brandDropdownExpanded = false }
                    ) {
                        filteredBrands.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    brand = option
                                    brandError = null
                                    brandDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = model,
                onValueChange = {
                    model = it
                    modelError = null
                },
                label = { Text("Model *") },
                placeholder = { Text("e.g., Splendor Plus") },
                isError = modelError != null,
                supportingText = modelError?.let { err -> { Text(err) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showMonthYearPicker = true }
                ) {
                    OutlinedTextField(
                        value = monthYear,
                        onValueChange = {},
                        label = { Text("Mfg Month-Year *") },
                        placeholder = { Text("MM-YYYY") },
                        readOnly = true,
                        enabled = false,
                        isError = monthYearError != null,
                        supportingText = monthYearError?.let { err -> { Text(err) } },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "Select month and year"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showMonthYearPicker = true }
                    )
                }

                OutlinedTextField(
                    value = vehicleNumber,
                    onValueChange = {
                        vehicleNumber = Formatters.sanitizeVehicleNumber(it)
                        regNumberError = null
                    },
                    label = { Text("Vehicle No *") },
                    placeholder = { Text("MH09GC1111") },
                    isError = regNumberError != null,
                    supportingText = regNumberError?.let { err -> { Text(err) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.weight(1.2f)
                )
            }

            OutlinedTextField(
                value = boughtFrom,
                onValueChange = {
                    boughtFrom = it
                    boughtFromError = null
                },
                label = { Text("Bought From *") },
                placeholder = { Text("e.g., Kolhapur Auction") },
                isError = boughtFromError != null,
                supportingText = boughtFromError?.let { err -> { Text(err) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )

            DatePickerField(
                label = "Buy Date *",
                dateMillis = buyDateMillis,
                onClick = { showBuyDatePicker = true }
            )

            HorizontalDivider()
            SectionHeader(number = "2", title = "Cost Breakdown (INR)")

            CurrencyTextField(
                value = buyPriceInput,
                onValueChange = {
                    buyPriceInput = it
                    buyPriceError = null
                },
                label = "Buy Price *",
                error = buyPriceError
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CurrencyTextField(
                    value = repairCostInput,
                    onValueChange = { repairCostInput = it },
                    label = "Repair Cost",
                    modifier = Modifier.weight(1f)
                )
                CurrencyTextField(
                    value = rtoCostInput,
                    onValueChange = { rtoCostInput = it },
                    label = "RTO / Paper",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CurrencyTextField(
                    value = transferCostInput,
                    onValueChange = { transferCostInput = it },
                    label = "Transfer Cost",
                    modifier = Modifier.weight(1f)
                )
                CurrencyTextField(
                    value = rentCostInput,
                    onValueChange = { rentCostInput = it },
                    label = "Rent Cost",
                    modifier = Modifier.weight(1f)
                )
            }

            CurrencyTextField(
                value = otherCostInput,
                onValueChange = { otherCostInput = it },
                label = "Other Cost"
            )

            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Total Landed Cost",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = Formatters.formatInr(totalLandedCost),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            HorizontalDivider()
            SectionHeader(number = "3", title = "Status & Pricing")

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                VehicleStatus.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = status == item,
                        onClick = { status = item },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = VehicleStatus.entries.size
                        )
                    ) {
                        Text(
                            text = item.displayName,
                            maxLines = 1
                        )
                    }
                }
            }

            CurrencyTextField(
                value = targetPriceInput,
                onValueChange = { targetPriceInput = it },
                label = "Target Selling Price"
            )

            if (status == VehicleStatus.SOLD) {
                DatePickerField(
                    label = "Sold Date *",
                    dateMillis = soldDateMillis,
                    onClick = { showSoldDatePicker = true }
                )

                CurrencyTextField(
                    value = soldPriceInput,
                    onValueChange = {
                        soldPriceInput = it
                        soldPriceError = null
                    },
                    label = "Sold Price *",
                    error = soldPriceError
                )

                if (soldPrice != null && soldPrice > 0.0) {
                    val previewProfit = soldPrice - totalLandedCost
                    val partnerCount = uiState.partnerProfiles.size.coerceAtLeast(1)
                    val shareEach = previewProfit / partnerCount
                    val profitColor = if (previewProfit >= 0.0) {
                        VahanBookColors.ProfitGreen
                    } else {
                        VahanBookColors.LossRed
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = VahanBookColors.badgeBackground(profitColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Net Profit",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = profitColor
                                )
                                Text(
                                    text = Formatters.formatSignedInr(previewProfit),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = profitColor
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Equal Share (÷ $partnerCount ${if (partnerCount == 1) "partner" else "partners"}): ${Formatters.formatSignedInr(shareEach)} each",
                                style = MaterialTheme.typography.bodySmall,
                                color = profitColor
                            )
                        }
                    }
                }
            }

            HorizontalDivider()
            SectionHeader(number = "4", title = "Remarks")

            OutlinedTextField(
                value = remarks,
                onValueChange = { remarks = it },
                label = { Text("Notes / Condition / Repairs") },
                placeholder = { Text("e.g., New rear tyre fitted, insurance valid...") },
                minLines = 3,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = submitForm,
                enabled = !uiState.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Saving...")
                } else {
                    Text(if (isEditMode) "Update Vehicle" else "Save Vehicle")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showMonthYearPicker) {
        MonthYearPickerDialog(
            initialMonthYear = monthYear,
            onMonthYearSelected = {
                monthYear = it
                monthYearError = null
            },
            onDismiss = { showMonthYearPicker = false }
        )
    }

    if (showBuyDatePicker) {
        VahanDatePickerDialog(
            initialDateMillis = buyDateMillis,
            onDateSelected = { buyDateMillis = it },
            onDismiss = { showBuyDatePicker = false }
        )
    }

    if (showSoldDatePicker) {
        VahanDatePickerDialog(
            initialDateMillis = soldDateMillis,
            onDateSelected = { soldDateMillis = it },
            onDismiss = { showSoldDatePicker = false }
        )
    }
}

@Composable
private fun SectionHeader(
    number: String,
    title: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = MaterialTheme.shapes.extraSmall,
            color = MaterialTheme.colorScheme.primary
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DatePickerField(
    label: String,
    dateMillis: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        OutlinedTextField(
            value = Formatters.formatDate(dateMillis),
            onValueChange = {},
            label = { Text(label) },
            readOnly = true,
            enabled = false,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = "Select date"
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClick = onClick)
        )
    }
}

@Composable
private fun CurrencyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val sanitized = raw.filter { it.isDigit() || it == '.' }
            if (sanitized.count { it == '.' } <= 1) {
                onValueChange(sanitized)
            }
        },
        label = { Text(label) },
        prefix = { Text("₹ ") },
        placeholder = { Text("0") },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { err -> { Text(err) } },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Next
        ),
        modifier = modifier.fillMaxWidth()
    )
}

private fun parseAmount(input: String): Double {
    return input.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
}

private fun formatEditableAmount(amount: Double): String {
    return if (amount % 1.0 == 0.0) {
        amount.toLong().toString()
    } else {
        amount.toString()
    }
}

private fun formatEditableOptionalAmount(amount: Double): String {
    return if (amount <= 0.0) "" else formatEditableAmount(amount)
}
