
package com.example.store_hisab_counter.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.store_hisab_counter.data.Customer
import com.example.store_hisab_counter.data.Transaction
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionScreen(
    customer: Customer,
    transaction: Transaction,
    currentLanguage: AppLanguage,
    onNavigateUp: () -> Unit,
    onSaveTransaction: (Double, Double, String, String?) -> Unit
) {
    val appText = LocalAppText.current
    var gaveAmount by remember { 
        val initialText = if (transaction.gave > 0) transaction.gave.toString() else ""
        mutableStateOf(TextFieldValue(initialText, TextRange(initialText.length))) 
    }
    var gotAmount by remember { 
        val initialText = if (transaction.got > 0) transaction.got.toString() else ""
        mutableStateOf(TextFieldValue(initialText, TextRange(initialText.length))) 
    }
    var description by remember { mutableStateOf(transaction.description) }
    var imagePath by remember { mutableStateOf(transaction.imagePath) }

    var isGaveFocused by remember { mutableStateOf(false) }
    var isGotFocused by remember { mutableStateOf(false) }
    var isDescriptionFocused by remember { mutableStateOf(false) }
    
    val avatarColor = getCustomerColor(customer.id)
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showImageOptions by remember { mutableStateOf(false) }
    var capturedImageUri by remember { mutableStateOf<Uri?>(null) }
    val scrollState = rememberScrollState()

    // Handle back button to hide keyboard or keypad
    BackHandler(enabled = isGaveFocused || isGotFocused || isDescriptionFocused) {
        keyboardController?.hide()
        focusManager.clearFocus()
        isGaveFocused = false
        isGotFocused = false
        isDescriptionFocused = false
    }

    // Helper to save image to internal storage
    fun saveImageToInternalStorage(uri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val file = File(context.filesDir, "trans_${System.currentTimeMillis()}.jpg")
            val outputStream = FileOutputStream(file)
            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val path = saveImageToInternalStorage(it)
            imagePath = path
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            capturedImageUri?.let { uri ->
                val path = saveImageToInternalStorage(uri)
                imagePath = path
            }
        }
    }

    if (showImageOptions) {
        AlertDialog(
            onDismissRequest = { showImageOptions = false },
            title = { Text(if (currentLanguage == AppLanguage.BN) "ছবি পরিবর্তন করুন" else "Change Photo") },
            text = { Text(appText.addPhotoText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showImageOptions = false
                        val file = File(context.cacheDir, "temp_image.jpg")
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )
                        capturedImageUri = uri
                        cameraLauncher.launch(uri)
                    }
                ) {
                    Text(appText.camera)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showImageOptions = false
                        galleryLauncher.launch("image/*")
                    }
                ) {
                    Text(appText.gallery)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (currentLanguage == AppLanguage.BN) "লেনদেন এডিট" else "Edit Transaction", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(Color.White)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    focusManager.clearFocus()
                    isGaveFocused = false
                    isGotFocused = false
                    isDescriptionFocused = false
                }
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(avatarColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = customer.name.take(2).uppercase(),
                            color = Color.DarkGray,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = customer.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val balanceLabel = if (customer.balance >= 0) appText.pabo else appText.debo
                        Text(
                            text = "$balanceLabel ৳ ${formatAmount(customer.balance, currentLanguage)}",
                            fontSize = 14.sp,
                            color = if (customer.balance >= 0) Color(0xFF388E3C) else Color(0xFFD32F2F)
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Dilam Input
                    OutlinedTextField(
                        value = gaveAmount,
                        onValueChange = { gaveAmount = it },
                        label = { Text(appText.gave) },
                        readOnly = true,
                        leadingIcon = { Text("৳", fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.padding(start = 8.dp)) },
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { 
                                isGaveFocused = it.isFocused 
                                if (it.isFocused) {
                                    isGotFocused = false
                                    isDescriptionFocused = false
                                }
                            },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF388E3C),
                            focusedLabelColor = Color(0xFF388E3C)
                        ),
                        supportingText = {
                            val result = evaluateExpression(gaveAmount.text)
                            if (gaveAmount.text.isNotEmpty()) {
                                Text("= ${formatAmount(result, currentLanguage)}")
                            }
                        }
                    )
                    // Pelam Input
                    OutlinedTextField(
                        value = gotAmount,
                        onValueChange = { gotAmount = it },
                        label = { Text(appText.got) },
                        readOnly = true,
                        leadingIcon = { Text("৳", fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.padding(start = 8.dp)) },
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { 
                                isGotFocused = it.isFocused 
                                if (it.isFocused) {
                                    isGaveFocused = false
                                    isDescriptionFocused = false
                                }
                            },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFD32F2F),
                            focusedLabelColor = Color(0xFFD32F2F)
                        ),
                        supportingText = {
                            val result = evaluateExpression(gotAmount.text)
                            if (gotAmount.text.isNotEmpty()) {
                                Text("= ${formatAmount(result, currentLanguage)}")
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(appText.description) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { 
                            isDescriptionFocused = it.isFocused 
                            if (it.isFocused) {
                                isGaveFocused = false
                                isGotFocused = false
                            }
                        }
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Image Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val photoHeader = if (currentLanguage == AppLanguage.BN) "লেনদেনের ছবি" else "Transaction Photo"
                    Text(photoHeader, fontWeight = FontWeight.Bold)
                    IconButton(
                        onClick = { showImageOptions = true },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF5F5F5))
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = "Change Photo", tint = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (imagePath != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.LightGray)
                    ) {
                        val bitmap = BitmapFactory.decodeFile(imagePath)
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Transaction Image",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                        IconButton(
                            onClick = { imagePath = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                .size(32.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Image", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF5F5F5))
                            .clickable { showImageOptions = true },
                        contentAlignment = Alignment.Center
                    ) {
                        val noPhotoText = if (currentLanguage == AppLanguage.BN) "কোনো ছবি নেই" else "No Photo"
                        Text(noPhotoText, color = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Update Button moved to the very bottom
                Button(
                    onClick = {
                        onSaveTransaction(
                            evaluateExpression(gaveAmount.text),
                            evaluateExpression(gotAmount.text),
                            description,
                            imagePath
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    val updateText = if (currentLanguage == AppLanguage.BN) "আপডেট করুন" else "Update"
                    Text(updateText, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                
                Spacer(modifier = Modifier.height(24.dp))
            }
            
            // Custom Keypad with slide-up animation
            AnimatedVisibility(
                visible = isGaveFocused || isGotFocused,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                CustomKeypad(
                    onAction = { action ->
                        if (isGaveFocused) {
                            gaveAmount = handleKeypadAction(gaveAmount, action, ::evaluateExpression)
                        } else if (isGotFocused) {
                            gotAmount = handleKeypadAction(gotAmount, action, ::evaluateExpression)
                        }
                    }
                )
            }
        }
    }
}
