
package com.example.store_hisab_counter.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.store_hisab_counter.data.Customer
import com.example.store_hisab_counter.data.Transaction
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionHistoryScreen(
    customer: Customer,
    transactions: List<Transaction>,
    currentLanguage: AppLanguage,
    onNavigateUp: () -> Unit,
    onDeleteTransaction: (Transaction) -> Unit,
    onTransactionClick: (Transaction) -> Unit
) {
    val appText = LocalAppText.current
    val context = LocalContext.current
    val avatarColor = getCustomerColor(customer.id)
    
    // Calculate running balances starting from oldest to newest
    val sortedChronological = transactions.sortedBy { it.date }
    var runningAcc = 0.0
    val transactionsWithBalance = sortedChronological.map { 
        runningAcc += (it.gave - it.got)
        it to runningAcc
    }.reversed() // Show newest at top

    val totalGave = transactions.sumOf { it.gave }
    val totalGot = transactions.sumOf { it.got }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(avatarColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = customer.name.take(2).uppercase(),
                                color = Color.DarkGray,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = customer.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val balanceLabel = if (customer.balance >= 0) appText.pabo else appText.debo
                            Text(
                                text = "$balanceLabel ৳ ${formatAmount(customer.balance, currentLanguage)}",
                                fontSize = 10.sp,
                                color = if (customer.balance >= 0) Color(0xFFD32F2F) else Color(0xFF388E3C),
                                maxLines = 1
                            )
                        }
                        
                        // Fixed Width Download Button Section
                        Column(
                            modifier = Modifier
                                .width(75.dp)
                                .padding(end = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { generatePdf(context, customer, transactions) }
                                .padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download, 
                                contentDescription = "Download", 
                                modifier = Modifier.size(23.dp),
                                tint = Color(0xFF0D47A1)
                            )
                            val downloadText = if (currentLanguage == AppLanguage.BN) "ডাউনলোড" else "Download"
                            Text(
                                text = downloadText, 
                                fontSize = 9.sp, 
                                color = Color(0xFF0D47A1),
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
            
            // Header Row
            Surface(
                color = Color(0xFFF5F5F5),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val detailsHeader = if (currentLanguage == AppLanguage.BN) "লেনদেনের বিবরণ" else "Transaction Details"
                    Text(text = detailsHeader, modifier = Modifier.weight(1.5f), style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                    Text(text = appText.gave, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = Color.Gray, textAlign = TextAlign.Center)
                    Text(text = appText.got, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = Color.Gray, textAlign = TextAlign.Center)
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                // Continuous background stripe for "Dilam" column
                Row(modifier = Modifier.fillMaxSize()) {
                    Spacer(modifier = Modifier.weight(1.5f))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFFEBEE).copy(alpha = 0.4f)))
                    Spacer(modifier = Modifier.weight(1f))
                }

                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(transactionsWithBalance) { (transaction, balance) ->
                        TransactionItem(
                            transaction = transaction,
                            runningBalance = balance,
                            currentLanguage = currentLanguage,
                            onClick = { onTransactionClick(transaction) }
                        )
                        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
                    }
                }
            }

            // Footer Total
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 16.dp, horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val totalHeader = if (currentLanguage == AppLanguage.BN) "মোট" else "Total"
                    Text(text = totalHeader, modifier = Modifier.weight(1.5f), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    
                    Text(
                        text = formatAmount(totalGave, currentLanguage),
                        modifier = Modifier.weight(1f),
                        color = Color(0xFFD32F2F),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        fontSize = 16.sp
                    )
                    
                    Text(
                        text = formatAmount(totalGot, currentLanguage),
                        modifier = Modifier.weight(1f),
                        color = Color(0xFF388E3C),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun TransactionItem(
    transaction: Transaction,
    runningBalance: Double,
    currentLanguage: AppLanguage,
    onClick: () -> Unit
) {
    val locale = if (currentLanguage == AppLanguage.BN) Locale("bn") else Locale.US
    val dateFormat = SimpleDateFormat("dd MMMM, yyyy", locale)
    val timeFormat = SimpleDateFormat("hh:mm a", Locale.US)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clickable { onClick() }
    ) {
        // Details Column
        Column(
            modifier = Modifier
                .weight(1.5f)
                .padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = dateFormat.format(transaction.date), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(text = timeFormat.format(transaction.date), fontSize = 13.sp, color = Color.Gray)
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (transaction.imagePath != null) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = "Has image",
                        modifier = Modifier.size(14.dp),
                        tint = Color.Gray
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (transaction.description.isNotEmpty()) {
                    Text(
                        text = transaction.description,
                        fontSize = 13.sp,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Dilam Column
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            if (transaction.gave > 0) {
                Text(
                    text = formatAmount(transaction.gave, currentLanguage),
                    color = Color(0xFFD32F2F),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }

        // Pelam Column
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            if (transaction.got > 0) {
                Text(
                    text = formatAmount(transaction.got, currentLanguage),
                    color = Color(0xFF388E3C),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}
