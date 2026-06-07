
package com.example.store_hisab_counter.ui

import android.net.Uri
import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.yalantis.ucrop.UCrop
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreSetupScreen(
    initialName: String = "",
    initialAvatar: String? = null,
    isEditMode: Boolean = false,
    currentLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onSave: (String, String?) -> Unit,
    onNavigateUp: () -> Unit = {}
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    
    var storeName by remember { mutableStateOf(initialName) }
    var isNameError by remember { mutableStateOf(false) }
    var isNameFocused by remember { mutableStateOf(false) }
    var avatarUri by remember { mutableStateOf<Uri?>(initialAvatar?.let { Uri.parse(it) }) }
    var showDialog by remember { mutableStateOf(false) }
    var tempPhotoUri by remember { mutableStateOf<Uri?>(null) }

    // Handle back button to hide keyboard if focused
    BackHandler(enabled = isNameFocused) {
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    val cropLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val resultUri = result.data?.let { UCrop.getOutput(it) }
            if (resultUri != null) {
                avatarUri = resultUri
            }
        }
    }

    fun startCrop(sourceUri: Uri) {
        val destinationUri = Uri.fromFile(File(context.cacheDir, "cropped_${System.currentTimeMillis()}.jpg"))
        val uCrop = UCrop.of(sourceUri, destinationUri)
            .withAspectRatio(1f, 1f)
            .withMaxResultSize(1000, 1000)
        
        val intent = uCrop.getIntent(context)
        cropLauncher.launch(intent)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { startCrop(it) }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            tempPhotoUri?.let { startCrop(it) }
        }
    }

    fun createImageUri(): Uri {
        val imageFile = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "temp_photo_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imageFile)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { 
                    val title = if (isEditMode) {
                        if (currentLanguage == AppLanguage.BN) "স্টোর সেটআপ" else "Store Setup"
                    } else {
                        if (currentLanguage == AppLanguage.BN) "আপনার স্টোর সেটআপ করুন" else "Setup Your Store"
                    }
                    Text(title) 
                },
                navigationIcon = {
                    if (isEditMode) {
                        IconButton(onClick = onNavigateUp) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    Row(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.6f))
                            .padding(2.dp)
                            .clickable { 
                                onLanguageChange(if (currentLanguage == AppLanguage.ENG) AppLanguage.BN else AppLanguage.ENG) 
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LanguageToggleItem(text = "Eng", isSelected = currentLanguage == AppLanguage.ENG)
                        LanguageToggleItem(text = "বাং", isSelected = currentLanguage == AppLanguage.BN)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFF8BBD0))
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(20.dp))
            
            // Avatar Box
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(
                        if (avatarUri != null) Color.Transparent 
                        else if (storeName.isNotBlank()) Color(0xFFF8BBD0)
                        else Color.LightGray.copy(alpha = 0.5f)
                    )
                    .clickable { showDialog = true },
                contentAlignment = Alignment.Center
            ) {
                if (avatarUri != null) {
                    AsyncImage(
                        model = avatarUri,
                        contentDescription = "Store Avatar",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else if (storeName.isNotBlank()) {
                    val avatarText = remember(storeName) {
                        val name = storeName.trim()
                        val words = name.split("\\s+".toRegex()).filter { it.isNotEmpty() }
                        if (words.size >= 2) {
                            (words[0].take(1) + words[1].take(1)).uppercase()
                        } else {
                            if (name.length >= 2) name.take(2).uppercase()
                            else if (name.isNotEmpty()) name.take(1).uppercase()
                            else "S"
                        }
                    }
                    Text(
                        text = avatarText,
                        fontSize = 40.sp,
                        color = Color(0xFFD32F2F),
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = "Add Photo",
                        modifier = Modifier.size(40.dp),
                        tint = Color.Gray
                    )
                }
            }
            
            val photoLabel = if (avatarUri != null) {
                if (currentLanguage == AppLanguage.BN) "ছবি পরিবর্তন করুন" else "Change Photo"
            } else {
                if (currentLanguage == AppLanguage.BN) "স্টোর লোগো যোগ করুন" else "Add Store Logo"
            }
            Text(
                text = photoLabel,
                style = MaterialTheme.typography.labelLarge,
                color = Color.Gray,
                modifier = Modifier.padding(top = 12.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            val nameLabel = if (isNameError) {
                if (currentLanguage == AppLanguage.BN) "দয়া করে স্টোরের নাম লিখুন" else "Please enter store name"
            } else {
                if (currentLanguage == AppLanguage.BN) "স্টোরের নাম" else "Store Name"
            }
            val namePlaceholder = if (currentLanguage == AppLanguage.BN) "আপনার স্টোরের নাম লিখুন" else "Enter your store name"

            OutlinedTextField(
                value = storeName,
                onValueChange = { 
                    storeName = it
                    if (it.isNotBlank()) isNameError = false
                },
                label = { Text(nameLabel) },
                placeholder = { Text(namePlaceholder) },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isNameFocused = it.isFocused },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                isError = isNameError,
                colors = OutlinedTextFieldDefaults.colors(
                    errorLabelColor = MaterialTheme.colorScheme.error,
                    errorBorderColor = MaterialTheme.colorScheme.error
                )
            )

            Spacer(modifier = Modifier.height(32.dp))

            val buttonText = if (isEditMode) {
                if (currentLanguage == AppLanguage.BN) "আপডেট করুন" else "Update"
            } else {
                if (currentLanguage == AppLanguage.BN) "শুরু করুন" else "Get Started"
            }
            Button(
                onClick = {
                    if (storeName.isNotBlank()) {
                        onSave(storeName, avatarUri?.toString())
                    } else {
                        isNameError = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
            ) {
                Text(
                    text = buttonText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (showDialog) {
            val dialogTitle = if (currentLanguage == AppLanguage.BN) "ছবি নির্বাচন করুন" else "Select Image"
            val cameraText = if (currentLanguage == AppLanguage.BN) "ক্যামেরা" else "Camera"
            val galleryText = if (currentLanguage == AppLanguage.BN) "গ্যালারি" else "Gallery"
            val removeText = if (currentLanguage == AppLanguage.BN) "ছবি মুছে ফেলুন" else "Remove Photo"
            val cancelText = if (currentLanguage == AppLanguage.BN) "বাতিল" else "Cancel"

            AlertDialog(
                onDismissRequest = { showDialog = false },
                title = { Text(dialogTitle) },
                text = {
                    Column {
                        ListItem(
                            headlineContent = { Text(cameraText) },
                            leadingContent = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
                            modifier = Modifier.clickable {
                                showDialog = false
                                val uri = createImageUri()
                                tempPhotoUri = uri
                                cameraLauncher.launch(uri)
                            }
                        )
                        ListItem(
                            headlineContent = { Text(galleryText) },
                            leadingContent = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) },
                            modifier = Modifier.clickable {
                                showDialog = false
                                galleryLauncher.launch("image/*")
                            }
                        )
                        if (avatarUri != null) {
                            ListItem(
                                headlineContent = { Text(removeText, color = Color.Red) },
                                leadingContent = { Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Red) },
                                modifier = Modifier.clickable {
                                    showDialog = false
                                    avatarUri = null
                                }
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showDialog = false }) {
                        Text(cancelText)
                    }
                }
            )
        }
    }
}
