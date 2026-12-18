package com.example.domain.model

/** City and state found for a 6-digit PIN code. */
data class PincodeLocation(
    val pincode: String,
    val city: String,
    val state: String
)
