package com.example.routerush

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeatSelectionScreen(
    api: RouteRushApi,
    busId: Int,
    date: String,
    price: Double,
    onSeatsSelected: (List<String>) -> Unit,
    onBack: () -> Unit
) {
    var bookedSeats by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedSeats by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        try {
            val response = api.getBookedSeats(busId, date)
            bookedSeats = response.bookedSeats
        } catch (e: Exception) {
            // handle error
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Select Seats") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            if (selectedSeats.isNotEmpty()) {
                BottomAppBar {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Total: ₹${selectedSeats.size * price}", style = MaterialTheme.typography.titleMedium)
                        Button(onClick = { onSeatsSelected(selectedSeats.toList()) }) {
                            Text("Proceed")
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(36) { index ->
                        val seatNumber = "S${index + 1}"
                        val isBooked = bookedSeats.contains(seatNumber)
                        val isSelected = selectedSeats.contains(seatNumber)

                        SeatItem(
                            seatNumber = seatNumber,
                            isBooked = isBooked,
                            isSelected = isSelected,
                            onClick = {
                                if (!isBooked) {
                                    val newSelection = selectedSeats.toMutableSet()
                                    if (isSelected) newSelection.remove(seatNumber)
                                    else newSelection.add(seatNumber)
                                    selectedSeats = newSelection
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SeatItem(seatNumber: String, isBooked: Boolean, isSelected: Boolean, onClick: () -> Unit) {
    val bgColor = when {
        isBooked -> Color.Gray
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (isSelected || isBooked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .clickable(enabled = !isBooked, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = seatNumber, color = contentColor)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    api: RouteRushApi,
    selectedSeats: List<String>,
    pricePerSeat: Double,
    onPaymentSuccess: (String) -> Unit,
    onBack: () -> Unit
) {
    var passengerName by remember { mutableStateOf("") }
    var passengerAge by remember { mutableStateOf("") }
    var passengerGender by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val totalAmount = selectedSeats.size * pricePerSeat

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Payment & Details") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } })
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Selected Seats: ${selectedSeats.joinToString()}", style = MaterialTheme.typography.titleMedium)
            Text("Total Amount: ₹$totalAmount", style = MaterialTheme.typography.titleMedium)
            Divider()
            
            // For simplicity, taking details for the first passenger only and replicating it.
            // In a real app, you'd have a list of passenger forms.
            Text("Passenger Details (Lead Passenger)", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(value = passengerName, onValueChange = { passengerName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = passengerAge, onValueChange = { passengerAge = it }, label = { Text("Age") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = passengerGender, onValueChange = { passengerGender = it }, label = { Text("Gender") }, modifier = Modifier.fillMaxWidth())

            if (errorMessage != null) {
                Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = {
                    isProcessing = true
                    coroutineScope.launch {
                        try {
                            val passengers = selectedSeats.map { seat ->
                                Passenger(passengerName, passengerAge.toIntOrNull() ?: 25, passengerGender, seat)
                            }
                            val response = api.processPayment(PaymentRequest(passengers, "card"))
                            if (response.status == "success") {
                                onPaymentSuccess(response.bookingId ?: "UNKNOWN")
                            } else {
                                errorMessage = response.message
                            }
                        } catch (e: Exception) {
                            errorMessage = e.message
                        } finally {
                            isProcessing = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isProcessing && passengerName.isNotBlank()
            ) {
                Text(if (isProcessing) "Processing..." else "Pay ₹$totalAmount")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TicketScreen(
    bookingId: String,
    onBackToHome: () -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Booking Confirmed") }) }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(32.dp).fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Success!", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            Text("Your Booking ID is:", style = MaterialTheme.typography.titleMedium)
            Text(bookingId, style = MaterialTheme.typography.headlineMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Spacer(modifier = Modifier.height(32.dp))
            Button(onClick = onBackToHome) {
                Text("Back to Home")
            }
        }
    }
}
