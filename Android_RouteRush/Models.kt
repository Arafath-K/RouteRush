package com.example.routerush

import com.google.gson.annotations.SerializedName

// ── Authentication ─────────────────────────────────────────────────────────

data class LoginRequest(
    val username: String,
    val password: String
)

data class RegisterRequest(
    val username: String,
    val email: String,
    val full_name: String,
    val phone: String,
    val password: String
)

data class AuthResponse(
    val status: String,
    val message: String,
    val user: User? = null
)

data class User(
    val id: Int,
    val username: String,
    @SerializedName("full_name") val fullName: String
)

// ── Search & Buses ──────────────────────────────────────────────────────────

data class SearchRequest(
    val from: String,
    val to: String,
    val date: String,
    @SerializedName("bus_type") val busType: String = "all"
)

data class SearchResponse(
    val buses: List<Bus>,
    val count: Int
)

data class Bus(
    val id: Int,
    @SerializedName("bus_name") val busName: String,
    @SerializedName("bus_number") val busNumber: String,
    @SerializedName("bus_type") val busType: String,
    val operator: String,
    @SerializedName("from_city") val fromCity: String,
    @SerializedName("to_city") val toCity: String,
    @SerializedName("departure_time") val departureTime: String,
    @SerializedName("arrival_time") val arrivalTime: String,
    val duration: String,
    val price: Double,
    @SerializedName("total_seats") val totalSeats: Int,
    @SerializedName("available_seats") val availableSeats: Int,
    val rating: Double,
    val amenities: List<String>
)

// ── Seats ───────────────────────────────────────────────────────────────────

data class SeatsResponse(
    @SerializedName("booked_seats") val bookedSeats: List<String>
)

// ── Payment & Booking ───────────────────────────────────────────────────────

data class PaymentRequest(
    val passengers: List<Passenger>,
    @SerializedName("payment_method") val paymentMethod: String
)

data class Passenger(
    val name: String,
    val age: Int,
    val gender: String,
    val seat: String
)

data class PaymentResponse(
    val status: String,
    val message: String?,
    @SerializedName("booking_id") val bookingId: String?,
    @SerializedName("transaction_id") val transactionId: String?,
    @SerializedName("total_amount") val totalAmount: Double?
)
