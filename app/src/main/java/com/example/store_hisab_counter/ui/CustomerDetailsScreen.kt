
package com.example.store_hisab_counter.ui

import android.Manifest
import android.app.DatePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.example.store_hisab_counter.data.Customer
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailsScreen(
    customer: Customer,
    currentLanguage: AppLanguage,
    onNavigateUp: () -> Unit,
    onEditCustomer: (Int) -> Unit,
    onDeleteCustomer: (Int) -> Unit,
    onReportClick: (Int) -> Unit,
    onSaveTransaction: (customerId: Int, gave: Double, got: Double, description: String, date: Long, imagePath: String?) -> Unit
) {
    val appText = LocalAppText.current
    var gaveAmount by remember { mutableStateOf(TextFieldValue("")) }
    var gotAmount by remember { mutableStateOf(TextFieldValue("")) }
    var description by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    
    // Image state
    var capturedImageUri by remember { mutableStateOf<Uri?>(null) }
    var imagePath by remember { mutableStateOf<String?>(null) }
    var showImageOptions by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    
    // Date state
    var selectedDate by remember { mutableStateOf(System.currentTimeMillis()) }
    val calendar = Calendar.getInstance()
    
    var isGaveFocused by remember { mutableStateOf(false) }
    var isGotFocused by remember { mutableStateOf(false) }
    var isDescriptionFocused by remember { mutableStateOf(false) }
    
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    val avatarColor = getCustomerColor(customer.id)

    // Handle lifecycle to refresh permission state when returning from settings
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember { mutableStateOf(false) }
    var hasStoragePermission by remember { mutableStateOf(false) }

    fun checkPermissions() {
        hasCameraPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        hasStoragePermission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                checkPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Permission Launchers
    val requestPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            checkPermissions()
            showImageOptions = true
        } else {
            showSettingsDialog = true
        }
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

    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance()
            cal.set(year, month, dayOfMonth)
            selectedDate = cal.timeInMillis
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(appText.deleteCustomerTitle) },
            text = { Text(appText.deleteCustomerText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteCustomer(customer.id)
                    }
                ) {
                    Text(appText.yes, color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(appText.no)
                }
            }
        )
    }

    if (showImageOptions) {
        AlertDialog(
            onDismissRequest = { showImageOptions = false },
            title = { Text(appText.addPhoto) },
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

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text(appText.permissionTitle) },
            text = { Text(appText.permissionText) },
            confirmButton = {
                TextButton(onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                    showSettingsDialog = false
                }) {
                    Text(appText.goToSettings)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text(appText.cancel)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(avatarColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = customer.name.take(2).uppercase(), fontWeight = FontWeight.Bold, color = Color.DarkGray)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(customer.name)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, modifier = Modifier.width(180.dp)) {
                        DropdownMenuItem(
                            text = { Text(appText.report, fontSize = 18.sp) },
                            leadingIcon = { Icon(Icons.Default.Assignment, contentDescription = null, modifier = Modifier.size(24.dp)) },
                            onClick = { showMenu = false; onReportClick(customer.id) }
                        )
                        DropdownMenuItem(
                            text = { Text(appText.edit, fontSize = 18.sp) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(24.dp)) },
                            onClick = { showMenu = false; onEditCustomer(customer.id) }
                        )
                        DropdownMenuItem(
                            text = { Text(appText.delete, fontSize = 18.sp) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(24.dp)) },
                            onClick = { showMenu = false; showDeleteDialog = true }
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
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
            Column(modifier = Modifier.padding(16.dp).weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(), 
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val balanceLabel = if (customer.balance >= 0) appText.pabo else appText.debo
                    Text(
                        text = "$balanceLabel ৳ ${formatAmount(customer.balance, currentLanguage)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (customer.balance >= 0) Color(0xFF388E3C) else Color(0xFFD32F2F)
                    )
                    Text(
                        text = getTimeAgo(customer.lastUpdatedAt, currentLanguage),
                        style = MaterialTheme.typography.bodySmall, 
                        color = Color.Gray
                    )
                }

                Spacer(modifier = Modifier.size(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gaveAmount,
                        onValueChange = { gaveAmount = it },
                        label = { Text(appText.gave) },
                        readOnly = true, 
                        leadingIcon = { Text("৳", fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(start = 8.dp)) },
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
                    OutlinedTextField(
                        value = gotAmount,
                        onValueChange = { gotAmount = it },
                        label = { Text(appText.got) },
                        readOnly = true,
                        leadingIcon = { Text("৳", fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(start = 8.dp)) },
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

                Spacer(modifier = Modifier.size(8.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(appText.description) },
                    leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(28.dp)) },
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

                Spacer(modifier = Modifier.size(16.dp))

                // Date Selection and Camera Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .wrapContentWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF5F5F5))
                            .clickable { datePickerDialog.show() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday, 
                            contentDescription = null, 
                            modifier = Modifier.size(18.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val dateFormat = if (currentLanguage == AppLanguage.BN) "dd MMM" else "dd MMM"
                        Text(
                            text = SimpleDateFormat(dateFormat, if (currentLanguage == AppLanguage.BN) Locale("bn") else Locale.US).format(Date(selectedDate)),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Black
                        )
                    }

                    IconButton(
                        onClick = {
                            val permissions = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.READ_MEDIA_IMAGES)
                            } else {
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.READ_EXTERNAL_STORAGE)
                            }

                            if (hasCameraPermission && hasStoragePermission) {
                                showImageOptions = true
                            } else {
                                requestPermissionLauncher.launch(permissions)
                            }
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF5F5F5))
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = "Take Photo",
                            tint = Color.Gray
                        )
                    }
                }

                Spacer(modifier = Modifier.size(16.dp))

                // Image Preview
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
                    Spacer(modifier = Modifier.size(16.dp))
                }

                Button(
                    onClick = {
                        val gave = evaluateExpression(gaveAmount.text)
                        val got = evaluateExpression(gotAmount.text)
                        if (gave == 0.0 && got == 0.0) {
                            Toast.makeText(context, appText.enterAmountToast, Toast.LENGTH_SHORT).show()
                        } else {
                            onSaveTransaction(customer.id, gave, got, description, selectedDate, imagePath)
                            gaveAmount = TextFieldValue("")
                            gotAmount = TextFieldValue("")
                            description = ""
                            imagePath = null
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text(appText.save, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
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
