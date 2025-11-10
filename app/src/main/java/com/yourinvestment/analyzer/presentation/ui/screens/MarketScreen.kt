package com.yourinvestment.analyzer.presentation.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yourinvestment.analyzer.data.api.*
import com.yourinvestment.analyzer.presentation.ui.theme.*
import com.yourinvestment.analyzer.presentation.utils.marketViewModel
import com.yourinvestment.analyzer.presentation.viewmodel.MarketTab
import com.yourinvestment.analyzer.presentation.viewmodel.MarketViewModel
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun MarketScreen(
    viewModel: MarketViewModel = marketViewModel()
) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val marketIndices by viewModel.marketIndices.collectAsState()
    val stockPrices by viewModel.stockPrices.collectAsState()
    val cryptoPrices by viewModel.cryptoPrices.collectAsState()
    val forexRates by viewModel.forexRates.collectAsState()
    val selectedStock by viewModel.selectedStock.collectAsState()
    val isLoadingDetails by viewModel.isLoadingDetails.collectAsState()
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Market Data") },
                actions = {
                    IconButton(onClick = { /* Refresh */ }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Tab Row
            TabRow(
                selectedTabIndex = selectedTab.ordinal
            ) {
                MarketTab.values().forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        text = { Text(tab.name.lowercase().capitalize()) }
                    )
                }
            }
            
            // Content
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn() + slideInHorizontally() with
                    fadeOut() + slideOutHorizontally()
                },
                label = "MarketTabContent"
            ) { tab ->
                when (tab) {
                    MarketTab.INDICES -> MarketIndicesContent(marketIndices)
                    MarketTab.STOCKS -> StockPricesContent(
                        stocks = stockPrices,
                        onStockClick = { viewModel.loadStockDetails(it) }
                    )
                    MarketTab.CRYPTO -> CryptoPricesContent(cryptoPrices)
                    MarketTab.FOREX -> ForexRatesContent(forexRates)
                }
            }
        }
    }
    
    // Stock Details Dialog
    selectedStock?.let { stock ->
        StockDetailsDialog(
            stock = stock,
            isLoading = isLoadingDetails,
            onDismiss = { viewModel.clearSelectedStock() }
        )
    }
}

@Composable
private fun MarketIndicesContent(indices: List<MarketIndex>) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(indices) { index ->
            MarketIndexCard(index)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarketIndexCard(index: MarketIndex) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = { }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = index.symbol,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = index.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = formatNumber(index.value),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (index.change >= 0) 
                            Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (index.change >= 0) PositiveGreen else NegativeRed
                    )
                    Text(
                        text = "${if (index.change >= 0) "+" else ""}${formatNumber(index.change)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (index.change >= 0) PositiveGreen else NegativeRed
                    )
                    Text(
                        text = "(${formatPercent(index.changePercent)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (index.change >= 0) PositiveGreen else NegativeRed
                    )
                }
            }
        }
    }
}

@Composable
private fun StockPricesContent(
    stocks: List<StockPrice>,
    onStockClick: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(stocks) { stock ->
            StockPriceCard(stock, onStockClick)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StockPriceCard(
    stock: StockPrice,
    onStockClick: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onStockClick(stock.symbol) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = stock.symbol,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stock.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Vol: ${formatVolume(stock.volume)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "$${formatNumber(stock.price)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${if (stock.change >= 0) "+" else ""}${formatNumber(stock.change)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (stock.change >= 0) PositiveGreen else NegativeRed
                )
                Text(
                    text = formatPercent(stock.changePercent),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (stock.change >= 0) PositiveGreen else NegativeRed
                )
            }
        }
    }
}

@Composable
private fun CryptoPricesContent(cryptos: List<CryptoPrice>) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(cryptos) { crypto ->
            CryptoPriceCard(crypto)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CryptoPriceCard(crypto: CryptoPrice) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = { }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = crypto.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "CRYPTO",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                Text(
                    text = crypto.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "MCap: ${formatMarketCap(crypto.marketCap)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "24h Vol: ${formatVolume(crypto.volume24h)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "$${formatNumber(crypto.price)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${if (crypto.change >= 0) "+" else ""}${formatNumber(crypto.change)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (crypto.change >= 0) PositiveGreen else NegativeRed
                )
                Text(
                    text = formatPercent(crypto.changePercent),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (crypto.change >= 0) PositiveGreen else NegativeRed
                )
            }
        }
    }
}

@Composable
private fun ForexRatesContent(rates: List<ForexRate>) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(rates) { rate ->
            ForexRateCard(rate)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ForexRateCard(rate: ForexRate) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = { }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = rate.pair,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Bid: ${formatNumber(rate.bid)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Ask: ${formatNumber(rate.ask)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = formatNumber(rate.rate),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${if (rate.change >= 0) "+" else ""}${formatNumber(rate.change)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (rate.change >= 0) PositiveGreen else NegativeRed
                )
                Text(
                    text = formatPercent(rate.changePercent),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (rate.change >= 0) PositiveGreen else NegativeRed
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StockDetailsDialog(
    stock: DetailedQuote,
    isLoading: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(stock.symbol, fontWeight = FontWeight.Bold)
                Text(
                    stock.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DetailRow("Price", "$${formatNumber(stock.price)}")
                    DetailRow("Change", "${if (stock.change >= 0) "+" else ""}${formatNumber(stock.change)} (${formatPercent(stock.changePercent)})")
                    Divider()
                    DetailRow("Day Range", "$${formatNumber(stock.dayLow)} - $${formatNumber(stock.dayHigh)}")
                    DetailRow("52 Week Range", "$${formatNumber(stock.week52Low)} - $${formatNumber(stock.week52High)}")
                    Divider()
                    DetailRow("Volume", formatVolume(stock.volume))
                    DetailRow("Market Cap", formatMarketCap(stock.marketCap))
                    DetailRow("P/E Ratio", formatNumber(stock.peRatio))
                    DetailRow("Dividend Yield", "${formatNumber(stock.dividendYield)}%")
                    Divider()
                    DetailRow("Bid/Ask", "$${formatNumber(stock.bid)} x ${stock.bidSize} / $${formatNumber(stock.ask)} x ${stock.askSize}")
                }
            }
        },
        confirmButton = {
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

private fun formatNumber(value: Double): String {
    return String.format("%.2f", value)
}

private fun formatPercent(value: Double): String {
    return "${if (value >= 0) "+" else ""}${String.format("%.2f", value)}%"
}

private fun formatVolume(volume: Long): String {
    return when {
        volume >= 1_000_000_000 -> String.format("%.2fB", volume / 1_000_000_000.0)
        volume >= 1_000_000 -> String.format("%.2fM", volume / 1_000_000.0)
        volume >= 1_000 -> String.format("%.2fK", volume / 1_000.0)
        else -> NumberFormat.getInstance(Locale.getDefault()).format(volume)
    }
}

private fun formatMarketCap(marketCap: Long): String {
    return when {
        marketCap >= 1_000_000_000_000 -> String.format("%.2fT", marketCap / 1_000_000_000_000.0)
        marketCap >= 1_000_000_000 -> String.format("%.2fB", marketCap / 1_000_000_000.0)
        marketCap >= 1_000_000 -> String.format("%.2fM", marketCap / 1_000_000.0)
        else -> NumberFormat.getInstance(Locale.getDefault()).format(marketCap)
    }
}