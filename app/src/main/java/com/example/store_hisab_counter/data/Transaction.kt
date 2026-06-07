package com.example.store_hisab_counter.data

import java.util.Date

data class Transaction(
    val id: Int,
    val customerId: Int,
    val gave: Double,
    val got: Double,
    val date: Date,
    val description: String,
    val imagePath: String? = null
) {
    val amount: Double get() = gave - got
}
