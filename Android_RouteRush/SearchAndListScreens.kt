package com.example.routerush

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    api: RouteRushApi,
    onSearch: (from: String, to: String, date: String) -> Unit
) {
    var fromCity by remember { mutableStateOf("") }
    var toCity by remember { mutableStateOf("") }
    // Default to tomorrow's date
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, 1)
    val defaultDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
    var travelDate by remember { mutableStateOf(defaultDate) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Search Buses") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = fromCity,
                onValueChange = { fromCity = it },
                label = { Text("From City (e.g. Chennai)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = toCity,
                onValueChange = { toCity = it },
                label = { Text("To City (e.g. Madurai)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = travelDate,
                onValueChange = { travelDate = it },
                label = { Text("Date (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (fromCity.isNotBlank() && toCity.isNotBlank()) {
                        onSearch(fromCity, toCity, travelDate)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Search")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusListScreen(
    api: RouteRushApi,
    from: String,
    to: String,
    date: String,
    onBusSelected: (busId: Int, price: Float) -> Unit,
    onBack: () -> Unit
) {
    var buses by remember { mutableStateOf<List<Bus>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            val response = api.searchBuses(SearchRequest(from, to, date))
            buses = response.buses
        } catch (e: Exception) {
            errorMessage = e.message
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("$from to $to") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (errorMessage != null) {
                Text("Error: $errorMessage", modifier = Modifier.align(Alignment.Center))
            } else if (buses.isEmpty()) {
                Text("No buses found.", modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(buses) { bus ->
                        BusCard(bus = bus, onClick = { onBusSelected(bus.id, bus.price.toFloat()) })
                    }
                }
            }
        }
    }
}

@Composable
fun BusCard(bus: Bus, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = bus.busName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(text = "₹${bus.price}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = bus.departureTime, style = MaterialTheme.typography.bodyLarge)
                    Text(text = bus.fromCity, style = MaterialTheme.typography.bodySmall)
                }
                Text(text = bus.duration, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = bus.arrivalTime, style = MaterialTheme.typography.bodyLarge)
                    Text(text = bus.toCity, style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "${bus.availableSeats} Seats Available", style = MaterialTheme.typography.bodySmall)
        }
    }
}
