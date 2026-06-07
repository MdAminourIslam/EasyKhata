
package com.example.store_hisab_counter.data

data class Customer(
    val id: Int,
    val name: String,
    val phone: String,
    val address: String,
    val balance: Double,
    val createdAt: Long,
    val lastUpdatedAt: Long,
    val lastActivityDate: Long
)
