
package com.example.store_hisab_counter

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.store_hisab_counter.data.Customer
import com.example.store_hisab_counter.data.CustomerRepository
import com.example.store_hisab_counter.data.Transaction
import com.example.store_hisab_counter.ui.AddCustomerScreen
import com.example.store_hisab_counter.ui.CustomerDetailsScreen
import com.example.store_hisab_counter.ui.CustomerListScreen
import com.example.store_hisab_counter.ui.EditCustomerScreen
import com.example.store_hisab_counter.ui.EditTransactionScreen
import com.example.store_hisab_counter.ui.NavGraph
import com.example.store_hisab_counter.ui.StoreSetupScreen
import com.example.store_hisab_counter.ui.TransactionDetailsScreen
import com.example.store_hisab_counter.ui.TransactionHistoryScreen
import com.example.store_hisab_counter.ui.theme.Store_Hisab_CounterTheme
import com.example.store_hisab_counter.ui.AppLanguage
import com.example.store_hisab_counter.ui.BanglaText
import com.example.store_hisab_counter.ui.EnglishText
import com.example.store_hisab_counter.ui.LocalAppText
import java.util.Date

class MainActivity : ComponentActivity() {

    private lateinit var repository: CustomerRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = CustomerRepository(this)

        enableEdgeToEdge()
        setContent {
            var currentLanguage by remember { mutableStateOf(AppLanguage.BN) }
            val appText = if (currentLanguage == AppLanguage.BN) BanglaText else EnglishText

            CompositionLocalProvider(LocalAppText provides appText) {
                Store_Hisab_CounterTheme {
                    val context = LocalContext.current
                    var showSettingsDialog by remember { mutableStateOf(false) }
                    
                    val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.READ_MEDIA_IMAGES)
                    } else {
                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.READ_EXTERNAL_STORAGE)
                    }

                    val permissionLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.RequestMultiplePermissions()
                    ) { permissions ->
                        val allGranted = permissions.values.all { it }
                        if (!allGranted) {
                            showSettingsDialog = true
                        }
                    }

                    LaunchedEffect(Unit) {
                        val missingPermissions = permissionsToRequest.filter {
                            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
                        }
                        if (missingPermissions.isNotEmpty()) {
                            permissionLauncher.launch(missingPermissions.toTypedArray())
                        }
                    }

                    if (showSettingsDialog) {
                        AlertDialog(
                            onDismissRequest = { showSettingsDialog = false },
                            title = { Text(appText.modalTitle) },
                            text = { Text(appText.modalText) },
                            confirmButton = {
                                TextButton(onClick = {
                                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                    context.startActivity(intent)
                                    showSettingsDialog = false
                                }) {
                                    Text(appText.sidebarSettings)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showSettingsDialog = false }) {
                                    Text(appText.ok)
                                }
                            }
                        )
                    }

                    val navController = rememberNavController()
                    var customers by remember { mutableStateOf(repository.loadCustomers()) }
                    var transactions by remember { mutableStateOf(repository.loadTransactions()) }
                    var storeName by remember { mutableStateOf(repository.getStoreName() ?: "") }
                    var storeAvatar by remember { mutableStateOf(repository.getStoreAvatar()) }

                    val sortedCustomers = customers.sortedByDescending { it.lastActivityDate }
                    val startDestination = if (storeName.isEmpty()) NavGraph.STORE_SETUP else NavGraph.CUSTOMER_LIST

                    NavHost(navController = navController, startDestination = startDestination) {
                        composable(NavGraph.STORE_SETUP) {
                            StoreSetupScreen(
                                initialName = storeName,
                                initialAvatar = storeAvatar,
                                isEditMode = storeName.isNotEmpty(),
                                currentLanguage = currentLanguage,
                                onLanguageChange = { currentLanguage = it },
                                onSave = { name, avatar ->
                                    repository.saveStoreName(name)
                                    repository.saveStoreAvatar(avatar)
                                    storeName = name
                                    storeAvatar = avatar
                                    navController.navigate(NavGraph.CUSTOMER_LIST) {
                                        popUpTo(NavGraph.STORE_SETUP) { inclusive = true }
                                    }
                                },
                                onNavigateUp = { navController.popBackStack() }
                            )
                        }
                        composable(NavGraph.CUSTOMER_LIST) {
                            CustomerListScreen(
                                customers = sortedCustomers,
                                storeName = storeName,
                                storeAvatar = storeAvatar,
                                currentLanguage = currentLanguage,
                                onLanguageChange = { currentLanguage = it },
                                onCustomerClick = { customerId ->
                                    navController.navigate("customer_details/$customerId")
                                },
                                onAddCustomerClick = {
                                    navController.navigate(NavGraph.ADD_CUSTOMER)
                                },
                                onStoreClick = {
                                    navController.navigate(NavGraph.STORE_SETUP)
                                }
                            )
                        }
                        composable(NavGraph.ADD_CUSTOMER) {
                            AddCustomerScreen(
                                currentLanguage = currentLanguage,
                                onAddCustomer = { name, phone, address ->
                                    val currentTime = System.currentTimeMillis()
                                    val newId = (customers.maxOfOrNull { it.id } ?: 0) + 1
                                    val newCustomer = Customer(
                                        id = newId, name = name, phone = phone, address = address,
                                        balance = 0.0, createdAt = currentTime, lastUpdatedAt = currentTime, lastActivityDate = currentTime
                                    )
                                    val transId = (transactions.maxOfOrNull { it.id } ?: 0) + 1
                                    val initialTransaction = Transaction(
                                        id = transId, customerId = newId, gave = 0.0, got = 0.0,
                                        date = Date(currentTime), description = "start", imagePath = null
                                    )
                                    customers = customers + newCustomer
                                    repository.saveCustomers(customers)
                                    transactions = transactions + initialTransaction
                                    repository.saveTransactions(transactions)
                                    navController.popBackStack()
                                },
                                onNavigateUp = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = NavGraph.CUSTOMER_DETAILS,
                            arguments = listOf(navArgument("customerId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val customerId = backStackEntry.arguments?.getInt("customerId")
                            val customer = customers.find { it.id == customerId }
                            if (customer != null) {
                                CustomerDetailsScreen(
                                    customer = customer,
                                    currentLanguage = currentLanguage,
                                    onNavigateUp = { navController.navigateUp() },
                                    onEditCustomer = { id -> navController.navigate("edit_customer/$id") },
                                    onDeleteCustomer = { id ->
                                        customers = customers.filter { it.id != id }
                                        repository.saveCustomers(customers)
                                        transactions = transactions.filter { it.customerId != id }
                                        repository.saveTransactions(transactions)
                                        navController.popBackStack()
                                    },
                                    onReportClick = { id -> navController.navigate("transaction_history/$id") },
                                    onSaveTransaction = { id, gave, got, description, timestamp, imagePath ->
                                        val newId = (transactions.maxOfOrNull { it.id } ?: 0) + 1
                                        val newTransaction = Transaction(
                                            id = newId, customerId = id, gave = gave, got = got,
                                            date = Date(timestamp), description = description, imagePath = imagePath
                                        )
                                        transactions = transactions + newTransaction
                                        repository.saveTransactions(transactions)
                                        customers = customers.map {
                                            if (it.id == id) it.copy(balance = it.balance + (gave - got), lastUpdatedAt = timestamp, lastActivityDate = timestamp)
                                            else it
                                        }
                                        repository.saveCustomers(customers)
                                        navController.navigate(NavGraph.CUSTOMER_LIST) {
                                            popUpTo(NavGraph.CUSTOMER_LIST) { inclusive = true }
                                        }
                                    }
                                )
                            }
                        }
                        composable(
                            route = NavGraph.EDIT_CUSTOMER,
                            arguments = listOf(navArgument("customerId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val customerId = backStackEntry.arguments?.getInt("customerId")
                            val customer = customers.find { it.id == customerId }
                            if (customer != null) {
                                EditCustomerScreen(
                                    customer = customer,
                                    currentLanguage = currentLanguage,
                                    onNavigateUp = { navController.navigateUp() },
                                    onEditCustomer = { name, phone, address ->
                                        customers = customers.map {
                                            if (it.id == customer.id) it.copy(name = name, phone = phone, address = address, lastUpdatedAt = System.currentTimeMillis())
                                            else it
                                        }
                                        repository.saveCustomers(customers)
                                        navController.navigate(NavGraph.CUSTOMER_LIST) {
                                            popUpTo(NavGraph.CUSTOMER_LIST) { inclusive = true }
                                        }
                                    }
                                )
                            }
                        }
                        composable(
                            route = NavGraph.TRANSACTION_HISTORY,
                            arguments = listOf(navArgument("customerId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val customerId = backStackEntry.arguments?.getInt("customerId")
                            val customer = customers.find { it.id == customerId }
                            if (customer != null) {
                                TransactionHistoryScreen(
                                    customer = customer,
                                    transactions = transactions.filter { it.customerId == customerId },
                                    currentLanguage = currentLanguage,
                                    onNavigateUp = { navController.navigateUp() },
                                    onDeleteTransaction = { transactionToDelete ->
                                        transactions = transactions.filter { it.id != transactionToDelete.id }
                                        repository.saveTransactions(transactions)
                                        customers = customers.map {
                                            if (it.id == customerId) it.copy(balance = it.balance - (transactionToDelete.gave - transactionToDelete.got), lastUpdatedAt = System.currentTimeMillis())
                                            else it
                                        }
                                        repository.saveCustomers(customers)
                                    },
                                    onTransactionClick = { transaction -> navController.navigate("transaction_details/${transaction.id}") }
                                )
                            }
                        }
                        composable(
                            route = NavGraph.TRANSACTION_DETAILS,
                            arguments = listOf(navArgument("transactionId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val transactionId = backStackEntry.arguments?.getInt("transactionId")
                            val transaction = transactions.find { it.id == transactionId }
                            if (transaction != null) {
                                TransactionDetailsScreen(
                                    transaction = transaction,
                                    onNavigateUp = { navController.navigateUp() },
                                    onDeleteTransaction = { transactionToDelete ->
                                        transactions = transactions.filter { it.id != transactionToDelete.id }
                                        repository.saveTransactions(transactions)
                                        customers = customers.map {
                                            if (it.id == transactionToDelete.customerId) it.copy(balance = it.balance - (transactionToDelete.gave - transactionToDelete.got), lastUpdatedAt = System.currentTimeMillis())
                                            else it
                                        }
                                        repository.saveCustomers(customers)
                                        navController.popBackStack()
                                    },
                                    onEditTransaction = { id -> navController.navigate("edit_transaction/$id") }
                                )
                            }
                        }
                        composable(
                            route = NavGraph.EDIT_TRANSACTION,
                            arguments = listOf(navArgument("transactionId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val transactionId = backStackEntry.arguments?.getInt("transactionId")
                            val transaction = transactions.find { it.id == transactionId }
                            val customer = customers.find { it.id == transaction?.customerId }
                            if (transaction != null && customer != null) {
                                EditTransactionScreen(
                                    customer = customer,
                                    transaction = transaction,
                                    currentLanguage = currentLanguage,
                                    onNavigateUp = { navController.navigateUp() },
                                    onSaveTransaction = { newGave, newGot, newDescription, newImagePath ->
                                        transactions = transactions.map {
                                            if (it.id == transactionId) it.copy(gave = newGave, got = newGot, description = newDescription, imagePath = newImagePath)
                                            else it
                                        }
                                        repository.saveTransactions(transactions)
                                        val balanceDiff = (newGave - newGot) - (transaction.gave - transaction.got)
                                        customers = customers.map {
                                            if (it.id == customer.id) it.copy(balance = it.balance + balanceDiff, lastUpdatedAt = System.currentTimeMillis())
                                            else it
                                        }
                                        repository.saveCustomers(customers)
                                        navController.navigate(NavGraph.CUSTOMER_LIST) {
                                            popUpTo(NavGraph.CUSTOMER_LIST) { inclusive = true }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
