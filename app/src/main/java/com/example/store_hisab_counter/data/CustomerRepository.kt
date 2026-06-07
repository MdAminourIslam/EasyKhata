
package com.example.store_hisab_counter.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class CustomerRepository(context: Context) {

    private val sharedPreferences = context.getSharedPreferences("customer_data", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun saveCustomers(customers: List<Customer>) {
        val json = gson.toJson(customers)
        sharedPreferences.edit().putString("customers", json).apply()
    }

    fun loadCustomers(): List<Customer> {
        val json = sharedPreferences.getString("customers", null)
        return if (json != null) {
            val type = object : TypeToken<List<Customer>>() {}.type
            gson.fromJson(json, type)
        } else {
            emptyList()
        }
    }

    fun saveTransactions(transactions: List<Transaction>) {
        val json = gson.toJson(transactions)
        sharedPreferences.edit().putString("transactions", json).apply()
    }

    fun loadTransactions(): List<Transaction> {
        val json = sharedPreferences.getString("transactions", null)
        return if (json != null) {
            val type = object : TypeToken<List<Transaction>>() {}.type
            gson.fromJson(json, type)
        } else {
            emptyList()
        }
    }

    fun saveStoreName(name: String) {
        sharedPreferences.edit().putString("store_name", name).apply()
    }

    fun getStoreName(): String? {
        return sharedPreferences.getString("store_name", null)
    }

    fun saveStoreAvatar(path: String?) {
        sharedPreferences.edit().putString("store_avatar", path).apply()
    }

    fun getStoreAvatar(): String? {
        return sharedPreferences.getString("store_avatar", null)
    }
}
