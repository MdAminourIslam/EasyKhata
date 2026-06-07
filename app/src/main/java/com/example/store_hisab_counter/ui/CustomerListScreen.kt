
package com.example.store_hisab_counter.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.store_hisab_counter.data.Customer
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerListScreen(
    customers: List<Customer>,
    storeName: String = "SA Store",
    storeAvatar: String? = null,
    currentLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onCustomerClick: (Int) -> Unit,
    onAddCustomerClick: () -> Unit,
    onStoreClick: () -> Unit
) {
    val appText = LocalAppText.current
    val netBalance = customers.sumOf { it.balance }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    
    // Modal state
    var showFeatureModal by remember { mutableStateOf(false) }
    
    val pagerState = rememberPagerState(pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    // Handle back button
    BackHandler(enabled = isSearchFocused || drawerState.isOpen || showFeatureModal) {
        if (showFeatureModal) {
            showFeatureModal = false
        } else if (drawerState.isOpen) {
            coroutineScope.launch { drawerState.close() }
        } else {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }

    // Modal Dialog for unimplemented features
    if (showFeatureModal) {
        AlertDialog(
            onDismissRequest = { showFeatureModal = false },
            title = { 
                Text(
                    text = appText.modalTitle, 
                    fontWeight = FontWeight.Bold, 
                    color = Color(0xFFD32F2F),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                ) 
            },
            text = { 
                Text(
                    text = appText.modalText,
                    textAlign = TextAlign.Center,
                    fontSize = 16.sp,
                    lineHeight = 22.sp
                ) 
            },
            confirmButton = {
                Button(
                    onClick = { showFeatureModal = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(appText.ok, color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    ModalDrawerSheet(
                        drawerContainerColor = Color.White,
                        drawerShape = RoundedCornerShape(0.dp),
                        modifier = Modifier.width(280.dp)
                    ) {
                        SidebarContent(
                            storeName = storeName,
                            storeAvatar = storeAvatar,
                            selectedLanguage = currentLanguage,
                            onLanguageChange = onLanguageChange,
                            onStoreClick = {
                                coroutineScope.launch { drawerState.close() }
                                onStoreClick()
                            },
                            onMenuItemClick = {
                                coroutineScope.launch { drawerState.close() }
                                showFeatureModal = true
                            }
                        )
                    }
                }
            },
            gesturesEnabled = true
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (storeAvatar != null) Color.Transparent else Color.White.copy(alpha = 0.8f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (storeAvatar != null) {
                                            AsyncImage(
                                                model = storeAvatar,
                                                contentDescription = "Store Avatar",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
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
                                                fontSize = 16.sp,
                                                color = Color(0xFFD32F2F),
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = storeName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            actions = {
                                IconButton(onClick = { 
                                    coroutineScope.launch { drawerState.open() } 
                                }) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "Menu",
                                        tint = Color.Black
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFF8BBD0))
                        )
                    },
                    bottomBar = {
                        BottomAppBar(
                            containerColor = Color.White,
                            tonalElevation = 8.dp,
                            modifier = Modifier
                                .navigationBarsPadding()
                                .height(100.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(64.dp)
                                        .padding(end = 8.dp)
                                        .background(
                                            color = (if (netBalance >= 0) Color(0xFF388E3C) else Color(0xFFD32F2F)).copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        Text(
                                            text = appText.netBalance,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.Gray,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "৳ ${formatAmount(netBalance, currentLanguage)}",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (netBalance >= 0) Color(0xFF388E3C) else Color(0xFFD32F2F),
                                            fontSize = 20.sp
                                        )
                                    }
                                }
                                
                                Button(
                                    onClick = onAddCustomerClick,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(64.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Add, 
                                            contentDescription = null, 
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            appText.addCustomer,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { paddingValues ->
                    val totalReceivable = customers.filter { it.balance >= 0 }.sumOf { it.balance }
                    val totalPayable = customers.filter { it.balance < 0 }.sumOf { it.balance }

                    Column(
                        modifier = Modifier
                            .padding(paddingValues)
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                focusManager.clearFocus()
                            }
                    ) {
                        // Summary Cards Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryCard(
                                title = appText.totalPabo,
                                amount = totalReceivable,
                                isSelected = pagerState.currentPage == 0,
                                color = Color(0xFF388E3C), // Green
                                modifier = Modifier.weight(1f),
                                currentLanguage = currentLanguage,
                                onClick = { 
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(0)
                                    }
                                }
                            )
                            SummaryCard(
                                title = appText.totalDebo,
                                amount = kotlin.math.abs(totalPayable),
                                isSelected = pagerState.currentPage == 1,
                                color = Color(0xFFD32F2F), // Red
                                modifier = Modifier.weight(1f),
                                currentLanguage = currentLanguage,
                                onClick = { 
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(1)
                                    }
                                }
                            )
                        }

                        // Custom Search Bar (Width reduced on right)
                        Box(
                            modifier = Modifier
                                .padding(start = 12.dp, end = 120.dp, top = 4.dp, bottom = 4.dp)
                                .fillMaxWidth()
                                .height(40.dp)
                                .background(Color.White, RoundedCornerShape(20.dp))
                                .border(1.dp, Color.LightGray, RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search, 
                                    contentDescription = null, 
                                    tint = Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (searchQuery.isEmpty()) {
                                        val placeholderText = if (isSearchFocused) appText.searchHint else appText.searchPlaceholder
                                        Text(
                                            text = placeholderText,
                                            fontSize = 12.sp, 
                                            color = Color.Gray,
                                            maxLines = 1
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        textStyle = TextStyle(fontSize = 14.sp, color = Color.Black),
                                        singleLine = true,
                                        cursorBrush = SolidColor(Color.Black),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { isSearchFocused = it.isFocused }
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear, 
                                            contentDescription = "Clear", 
                                            tint = Color.Gray,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.Top
                        ) { pageIndex ->
                            val sortedCustomers = customers.sortedByDescending { it.lastActivityDate }

                            val filteredCustomers = sortedCustomers.filter { customer ->
                                val matchesTab = when (pageIndex) {
                                    0 -> customer.balance >= 0 
                                    1 -> customer.balance < 0  
                                    else -> true
                                }
                                val matchesSearch = customer.name.contains(searchQuery, ignoreCase = true) || 
                                                   customer.phone.contains(searchQuery)
                                matchesTab && matchesSearch
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = "${appText.customerCount}: ${formatAmount(filteredCustomers.size.toDouble(), currentLanguage).substringBefore(".")}",
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )

                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    items(filteredCustomers) { customer ->
                                        CustomerListItem(customer = customer, currentLanguage = currentLanguage, onCustomerClick = onCustomerClick)
                                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color.LightGray.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SidebarContent(
    storeName: String,
    storeAvatar: String?,
    selectedLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onStoreClick: () -> Unit,
    onMenuItemClick: () -> Unit
) {
    val appText = LocalAppText.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Header Section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(Color(0xFFF8BBD0))
                .padding(24.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clickable { onStoreClick() }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(if (storeAvatar != null) Color.Transparent else Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            if (storeAvatar != null) {
                                AsyncImage(
                                    model = storeAvatar,
                                    contentDescription = "Store Avatar",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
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
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD32F2F)
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .shadow(elevation = 2.dp, shape = CircleShape),
                            color = Color.White,
                            shape = CircleShape,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Store",
                                    tint = Color.Black,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.6f))
                            .padding(2.dp)
                            .clickable { 
                                onLanguageChange(if (selectedLanguage == AppLanguage.ENG) AppLanguage.BN else AppLanguage.ENG) 
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LanguageToggleItem(text = "Eng", isSelected = selectedLanguage == AppLanguage.ENG)
                        LanguageToggleItem(text = "বাং", isSelected = selectedLanguage == AppLanguage.BN)
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = storeName,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Menu Items
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 8.dp)
        ) {
            item { SidebarMenuItem(icon = Icons.Default.Settings, title = appText.sidebarSettings, onClick = onMenuItemClick) }
            item { SidebarMenuItem(icon = Icons.Default.Backup, title = appText.sidebarBackup, onClick = onMenuItemClick) }
            item { HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = Color.LightGray.copy(alpha = 0.5f)) }
            item { SidebarMenuItem(icon = Icons.Default.Share, title = appText.sidebarShare, onClick = onMenuItemClick) }
            item { SidebarMenuItem(icon = Icons.Default.Star, title = appText.sidebarRating, onClick = onMenuItemClick) }
            item { SidebarMenuItem(icon = Icons.Default.Feedback, title = appText.sidebarFeedback, onClick = onMenuItemClick) }
            item { SidebarMenuItem(icon = Icons.Default.Help, title = appText.sidebarHelp, onClick = onMenuItemClick) }
            item { SidebarMenuItem(icon = Icons.Default.Info, title = appText.sidebarAbout, onClick = onMenuItemClick) }
            item { SidebarMenuItem(icon = Icons.Default.PrivacyTip, title = appText.sidebarPrivacy, onClick = onMenuItemClick) }
        }
    }
}

@Composable
fun LanguageToggleItem(text: String, isSelected: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (isSelected) Color(0xFFD32F2F) else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isSelected) Color.White else Color.Black,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SidebarMenuItem(
    icon: ImageVector,
    title: String,
    iconColor: Color = Color.Gray,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(24.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = Color.DarkGray
        )
    }
}

@Composable
fun SummaryCard(
    title: String,
    amount: Double,
    isSelected: Boolean,
    color: Color,
    modifier: Modifier,
    currentLanguage: AppLanguage,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(80.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) color.copy(alpha = 0.1f) else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, color) else null
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, style = MaterialTheme.typography.labelLarge, color = Color.Gray)
            Text(
                text = "৳ ${formatAmount(amount, currentLanguage)}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color,
                fontSize = 20.sp
            )
        }
    }
}

@Composable
fun CustomerListItem(customer: Customer, currentLanguage: AppLanguage, onCustomerClick: (Int) -> Unit) {
    val avatarColor = getCustomerColor(customer.id)
    val timeAgo = getTimeAgo(customer.lastActivityDate, currentLanguage)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCustomerClick(customer.id) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(avatarColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (customer.name.length >= 2) customer.name.take(2).uppercase() else customer.name.uppercase(),
                fontWeight = FontWeight.Bold,
                color = Color.DarkGray
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = customer.name, 
                style = MaterialTheme.typography.bodyLarge, 
                fontWeight = FontWeight.Bold
            )
            Text(
                text = timeAgo,
                style = MaterialTheme.typography.bodySmall, 
                color = Color.Gray
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "৳ ${formatAmount(kotlin.math.abs(customer.balance), currentLanguage)}",
                color = if (customer.balance >= 0) Color(0xFF388E3C) else Color(0xFFD32F2F),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.Gray,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
