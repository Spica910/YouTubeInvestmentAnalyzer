package com.yourinvestment.analyzer.presentation.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yourinvestment.analyzer.data.database.entities.PortfolioHoldingEntity
import com.yourinvestment.analyzer.data.database.entities.PortfolioTransactionEntity
import com.yourinvestment.analyzer.presentation.ui.components.LineChart
import com.yourinvestment.analyzer.presentation.ui.theme.*
import com.yourinvestment.analyzer.presentation.utils.portfolioViewModel
import com.yourinvestment.analyzer.presentation.viewmodel.PortfolioViewModel
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioScreen(
    viewModel: PortfolioViewModel = portfolioViewModel()
) {
    val holdings by viewModel.holdings.collectAsState()
    val totalValue by viewModel.totalValue.collectAsState()
    val totalProfitLoss by viewModel.totalProfitLoss.collectAsState()
    val performanceHistory by viewModel.performanceHistory.collectAsState()
    val recentTransactions by viewModel.recentTransactions.collectAsState()
    
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedHolding by remember { mutableStateOf<PortfolioHoldingEntity?>(null) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Portfolio") },
                actions = {
                    IconButton(onClick = { viewModel.refreshPrices() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Holding")
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Portfolio Summary
            item {
                PortfolioSummaryCard(
                    totalValue = totalValue ?: 0.0,
                    totalProfitLoss = totalProfitLoss ?: 0.0,
                    holdingsCount = holdings.size
                )
            }
            
            // Performance Chart
            if (performanceHistory.isNotEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "Portfolio Performance",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                            
                            val chartData = performanceHistory
                                .sortedBy { it.date }
                                .map { performance ->
                                    val date = LocalDateTime.ofInstant(
                                        Instant.ofEpochMilli(performance.date),
                                        ZoneId.systemDefault()
                                    ).format(DateTimeFormatter.ofPattern("MM/dd"))
                                    date to performance.totalValue.toFloat()
                                }
                            
                            if (chartData.isNotEmpty()) {
                                LineChart(
                                    data = chartData,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp),
                                    lineColor = if ((totalProfitLoss ?: 0.0) >= 0) 
                                        PositiveGreen else NegativeRed
                                )
                            }
                        }
                    }
                }
            }
            
            // Holdings
            if (holdings.isNotEmpty()) {
                item {
                    Text(
                        text = "Holdings",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                items(holdings) { holding ->
                    HoldingCard(
                        holding = holding,
                        onClick = { selectedHolding = holding }
                    )
                }
            } else {
                item {
                    EmptyPortfolioState(
                        onAddHolding = { showAddDialog = true }
                    )
                }
            }
            
            // Recent Transactions
            if (recentTransactions.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent Transactions",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                items(recentTransactions.take(5)) { transaction ->
                    TransactionItem(transaction)
                }
            }
        }
    }
    
    // Add Holding Dialog
    if (showAddDialog) {
        AddHoldingDialog(
            onConfirm = { symbol, name, assetType, quantity, price, notes ->
                viewModel.addHolding(symbol, name, assetType, quantity, price, notes)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
    
    // Holding Details Dialog
    selectedHolding?.let { holding ->
        HoldingDetailsDialog(
            holding = holding,
            onSell = { quantity, price ->
                viewModel.sellHolding(holding.symbol, quantity, price)
                selectedHolding = null
            },
            onDismiss = { selectedHolding = null }
        )
    }
}

@Composable
private fun PortfolioSummaryCard(
    totalValue: Double,
    totalProfitLoss: Double,
    holdingsCount: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (totalProfitLoss >= 0) 
                PositiveGreen.copy(alpha = 0.1f) 
            else NegativeRed.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Total Portfolio Value",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "$${formatCurrency(totalValue)}",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (totalProfitLoss >= 0) 
                        Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                    contentDescription = null,
                    tint = if (totalProfitLoss >= 0) PositiveGreen else NegativeRed
                )
                Text(
                    text = "${if (totalProfitLoss >= 0) "+" else ""}${formatCurrency(totalProfitLoss)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (totalProfitLoss >= 0) PositiveGreen else NegativeRed,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "(${formatPercent(if (totalValue > 0) (totalProfitLoss / (totalValue - totalProfitLoss)) * 100 else 0.0)})",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (totalProfitLoss >= 0) PositiveGreen else NegativeRed
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "$holdingsCount Holdings",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HoldingCard(
    holding: PortfolioHoldingEntity,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = holding.symbol,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = holding.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${formatQuantity(holding.quantity)} shares @ $${formatCurrency(holding.averagePrice)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "$${formatCurrency(holding.totalValue)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${if (holding.profitLoss >= 0) "+" else ""}${formatCurrency(holding.profitLoss)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (holding.profitLoss >= 0) PositiveGreen else NegativeRed
                )
                Text(
                    text = formatPercent(holding.profitLossPercent),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (holding.profitLoss >= 0) PositiveGreen else NegativeRed
                )
            }
        }
    }
}

@Composable
private fun TransactionItem(transaction: PortfolioTransactionEntity) {
    ListItem(
        leadingContent = {
            Icon(
                imageVector = when (transaction.type) {
                    "BUY" -> Icons.Default.Add
                    "SELL" -> Icons.Default.Remove
                    else -> Icons.Default.SwapHoriz
                },
                contentDescription = transaction.type,
                tint = when (transaction.type) {
                    "BUY" -> PositiveGreen
                    "SELL" -> NegativeRed
                    else -> MaterialTheme.colorScheme.primary
                }
            )
        },
        headlineContent = {
            Text("${transaction.type} ${transaction.symbol}")
        },
        supportingContent = {
            Text("${formatQuantity(transaction.quantity)} @ $${formatCurrency(transaction.price)}")
        },
        trailingContent = {
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "$${formatCurrency(transaction.total)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = formatDateTime(transaction.transactionDate),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
private fun EmptyPortfolioState(onAddHolding: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = Icons.Default.AccountBalance,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "No holdings yet",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "Add your first investment to start tracking your portfolio",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Button(onClick = onAddHolding) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Add Holding")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddHoldingDialog(
    onConfirm: (String, String, String, Double, Double, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var symbol by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var assetType by remember { mutableStateOf("STOCK") }
    var quantity by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Holding") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = symbol,
                    onValueChange = { symbol = it.uppercase() },
                    label = { Text("Symbol") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                ExposedDropdownMenuBox(
                    expanded = false,
                    onExpandedChange = { }
                ) {
                    OutlinedTextField(
                        value = assetType,
                        onValueChange = { },
                        label = { Text("Type") },
                        modifier = Modifier.fillMaxWidth(),
                        readOnly = true
                    )
                }
                
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Quantity") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("Price per Share") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val qty = quantity.toDoubleOrNull() ?: 0.0
                    val prc = price.toDoubleOrNull() ?: 0.0
                    if (symbol.isNotBlank() && name.isNotBlank() && qty > 0 && prc > 0) {
                        onConfirm(symbol, name, assetType, qty, prc, notes.ifBlank { null })
                    }
                }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HoldingDetailsDialog(
    holding: PortfolioHoldingEntity,
    onSell: (Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    var sellQuantity by remember { mutableStateOf("") }
    var sellPrice by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(holding.symbol, fontWeight = FontWeight.Bold)
                Text(
                    holding.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DetailRow("Quantity", formatQuantity(holding.quantity))
                DetailRow("Avg Price", "$${formatCurrency(holding.averagePrice)}")
                DetailRow("Current Price", "$${formatCurrency(holding.currentPrice)}")
                DetailRow("Total Value", "$${formatCurrency(holding.totalValue)}")
                DetailRow(
                    "Profit/Loss",
                    "${if (holding.profitLoss >= 0) "+" else ""}${formatCurrency(holding.profitLoss)} (${formatPercent(holding.profitLossPercent)})"
                )
                
                Divider()
                
                Text(
                    "Sell Position",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                
                OutlinedTextField(
                    value = sellQuantity,
                    onValueChange = { sellQuantity = it },
                    label = { Text("Quantity to Sell") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                OutlinedTextField(
                    value = sellPrice,
                    onValueChange = { sellPrice = it },
                    label = { Text("Sell Price") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val qty = sellQuantity.toDoubleOrNull() ?: 0.0
                    val price = sellPrice.toDoubleOrNull() ?: 0.0
                    if (qty > 0 && price > 0) {
                        onSell(qty, price)
                    }
                }
            ) {
                Text("Sell")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun formatCurrency(value: Double): String {
    return NumberFormat.getCurrencyInstance(Locale.US).format(value).removePrefix("$")
}

private fun formatQuantity(value: Double): String {
    return if (value % 1 == 0.0) {
        value.toInt().toString()
    } else {
        String.format("%.2f", value)
    }
}

private fun formatPercent(value: Double): String {
    return "${if (value >= 0) "+" else ""}${String.format("%.2f", value)}%"
}

private fun formatDateTime(timestamp: Long): String {
    val dateTime = LocalDateTime.ofInstant(
        Instant.ofEpochMilli(timestamp),
        ZoneId.systemDefault()
    )
    return dateTime.format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
}