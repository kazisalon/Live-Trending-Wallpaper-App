package com.salon.wallpaperapp

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.DisplayMetrics
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.work.*
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Settings Activity for Year Calendar Wallpaper
 * Shows current year progress and allows setting the live wallpaper
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Install splash screen
        val splashScreen = installSplashScreen()
        
        super.onCreate(savedInstanceState)
        
        // Ensure background updates are correctly scheduled whenever app opens
        // We use force=true here to "kick" the system in case it killed our worker
        WorkScheduler.scheduleNextUpdate(this, force = true)
        
        setContent {
            YearCalendarTheme {
                YearCalendarSettingsScreen()
            }
        }
    }

    @Composable
    fun YearCalendarTheme(content: @Composable () -> Unit) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = Color(0xFFDC143C),
                secondary = Color(0xFFDC143C),
                background = Color(0xFF0A0A0A),
                surface = Color(0xFF1C1C1E),
                onPrimary = Color.White,
                onSecondary = Color.White,
                onBackground = Color.White,
                onSurface = Color.White
            ),
            content = content
        )
    }

    @Composable
    fun YearCalendarSettingsScreen() {
        val context = androidx.compose.ui.platform.LocalContext.current
        val prefs = remember { context.getSharedPreferences("wallpaper_prefs", android.content.Context.MODE_PRIVATE) }
        val scrollState = rememberScrollState()
        
        // Dialog management
        var showPicker by remember { mutableStateOf(false) }
        var showWorkConfirmation by remember { mutableStateOf<Int?>(null) } // Target screen to set
        var showPreview by remember { mutableStateOf(false) } // Preview screen state
        var showAbout by remember { mutableStateOf(false) } // About screen state
        var showPrivacyPolicy by remember { mutableStateOf(false) } // Privacy Policy screen state
        
        // Color options
        val colorOptions = listOf(
            "#DC143C", // Deep Red
            "#00E5FF", // Neon Blue
            "#00C853", // Emerald Green
            "#FFD600"  // Golden Yellow
        )
        
        var selectedColorHex by remember { 
            mutableStateOf(prefs.getString("accent_color", "#DC143C") ?: "#DC143C") 
        }
        
        val accentColor = Color(android.graphics.Color.parseColor(selectedColorHex))

        // Get current year statistics
        val calendar = Calendar.getInstance()
        val currentYear = calendar.get(Calendar.YEAR)
        val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
        val totalDaysInYear = if (isLeapYear(currentYear)) 366 else 365
        val daysRemaining = totalDaysInYear - dayOfYear
        val percentComplete = (dayOfYear.toFloat() / totalDaysInYear * 100).toInt()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A0A0A),
                            Color(0xFF1A1A1A)
                        )
                    )
                )
                .systemBarsPadding()
        ) {
            if (!showPreview && !showAbout && !showPrivacyPolicy) {
                // Main Settings Screen
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 20.dp)
                        .padding(top = 16.dp, bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                // Title with Info Icon
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Live Dots",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = androidx.compose.ui.text.TextStyle(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White,
                                    accentColor.copy(alpha = 0.9f)
                                )
                            )
                        )
                    )
                    
                    Spacer(modifier = Modifier.width(12.dp))
                    
                    // Info Icon Button
                    IconButton(
                        onClick = { showAbout = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "About",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Text(
                    text = "Year Calendar Wallpaper",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = accentColor.copy(alpha = 0.85f),
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 28.dp)
                )


                // Current Year Info - Glassmorphism Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.2f),
                                        accentColor.copy(alpha = 0.3f)
                                    )
                                ),
                                shape = RoundedCornerShape(20.dp)
                            ),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF1C1C1E).copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 8.dp
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Current Year",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFAAAAAA),
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            Text(
                                text = "$currentYear",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            LinearProgressIndicator(
                                progress = dayOfYear.toFloat() / totalDaysInYear,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = accentColor,
                                trackColor = Color(0xFF3A3A3C),
                            )

                            Text(
                                text = "$percentComplete% Complete",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor.copy(alpha = 0.9f),
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    }
                }

                // Color Selection
                Text(
                    text = "Accent Color",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    colorOptions.forEach { colorHex ->
                        val isSelected = selectedColorHex == colorHex
                        val optionColor = Color(android.graphics.Color.parseColor(colorHex))
                        val scale by animateFloatAsState(
                            targetValue = if (isSelected) 1.15f else 1f,
                            animationSpec = tween(durationMillis = 200)
                        )
                        
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .padding(6.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .scale(scale)
                                    .shadow(
                                        elevation = if (isSelected) 12.dp else 4.dp,
                                        shape = androidx.compose.foundation.shape.CircleShape,
                                        spotColor = if (isSelected) optionColor else Color.Black
                                    ),
                                color = optionColor,
                                shape = androidx.compose.foundation.shape.CircleShape,
                                onClick = {
                                    selectedColorHex = colorHex
                                    prefs.edit().putString("accent_color", colorHex).apply()
                                },
                                border = if (isSelected) BorderStroke(3.dp, Color.White.copy(alpha = 0.8f)) else null
                            ) {}
                        }
                    }
                }

                // Days Statistics - Enhanced Cards
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Days Lived
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.15f),
                                        Color.White.copy(alpha = 0.05f)
                                    )
                                ),
                                shape = RoundedCornerShape(18.dp)
                            ),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF1C1C1E).copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 6.dp
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Days Lived",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFAAAAAA),
                                letterSpacing = 0.5.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            Text(
                                text = "$dayOfYear",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }

                    // Days Remaining
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.3f),
                                        accentColor.copy(alpha = 0.1f)
                                    )
                                ),
                                shape = RoundedCornerShape(18.dp)
                            ),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF1C1C1E).copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 6.dp
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Days Left",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFAAAAAA),
                                letterSpacing = 0.5.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            Text(
                                text = "$daysRemaining",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor
                            )
                        }
                    }
                }

                // Motivation Card - Glassmorphism
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp)
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.15f),
                                    accentColor.copy(alpha = 0.2f)
                                )
                            ),
                            shape = RoundedCornerShape(20.dp)
                        ),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1C1C1E).copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = 6.dp
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "\"Make each day count. You have $daysRemaining days left in $currentYear.\"",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.95f),
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp,
                            letterSpacing = 0.2.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Premium Preview Button with Gradient
                Button(
                    onClick = { showPreview = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(16.dp),
                            spotColor = accentColor.copy(alpha = 0.5f)
                        ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        accentColor,
                                        accentColor.copy(alpha = 0.8f)
                                    )
                                ),
                                shape = RoundedCornerShape(16.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Preview Wallpaper",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
                }
            } else if (showPreview) {
                // Preview Screen
                PreviewScreen(
                    accentColorHex = selectedColorHex,
                    onBack = { showPreview = false },
                    onApply = { 
                        showPreview = false
                        showPicker = true 
                    }
                )
            } else if (showAbout) {
                // About Screen
                AboutScreen(
                    onBack = { showAbout = false },
                    onPrivacyPolicyClick = {
                        showAbout = false
                        showPrivacyPolicy = true
                    },
                    accentColor = accentColor
                )
            } else if (showPrivacyPolicy) {
                // Privacy Policy Screen
                PrivacyPolicyScreen(
                    onBack = { showPrivacyPolicy = false },
                    accentColor = accentColor
                )
            }
        }

        // --- Custom Pickers ---

        if (showPicker) {
            WallpaperPickerPopup(
                onDismiss = { showPicker = false },
                onOptionSelected = { target ->
                    showPicker = false
                    showWorkConfirmation = target
                },
                accentColor = accentColor
            )
        }

        showWorkConfirmation?.let { target ->
            DailyUpdateConfirmationPopup(
                onDismiss = { showWorkConfirmation = null },
                onConfirm = {
                    showWorkConfirmation = null
                    setStaticWallpaper(target, selectedColorHex)
                },
                accentColor = accentColor
            )
        }
    }

    @Composable
    fun PreviewScreen(
        accentColorHex: String,
        onBack: () -> Unit,
        onApply: () -> Unit
    ) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val accentColor = Color(android.graphics.Color.parseColor(accentColorHex))
        
        // Get screen dimensions for rendering
        val displayMetrics = context.resources.displayMetrics
        val screenWidth = displayMetrics.widthPixels
        val screenHeight = displayMetrics.heightPixels
        
        // Render wallpaper bitmap
        val wallpaperBitmap = remember(accentColorHex) {
            WallpaperRenderer.renderWallpaper(screenWidth, screenHeight, accentColorHex)
        }
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Wallpaper Preview
            Image(
                bitmap = wallpaperBitmap.asImageBitmap(),
                contentDescription = "Wallpaper Preview",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            
            // Top Bar with Back Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.TopStart),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .background(
                            Color.Black.copy(alpha = 0.5f),
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Text(
                    text = "Preview",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .background(
                            Color.Black.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            
            // Bottom Apply Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.8f)
                            )
                        )
                    )
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onApply,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "Apply Wallpaper",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                
                Text(
                    text = "This is how your wallpaper will look",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }
    }

    @Composable
    fun WallpaperPickerPopup(
        onDismiss: () -> Unit,
        onOptionSelected: (Int) -> Unit,
        accentColor: Color
    ) {
        Dialog(onDismissRequest = onDismiss) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEFEFF4)) 
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 24.dp, horizontal = 16.dp)
                ) {
                    Text(
                        text = "Set wallpaper",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Black,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
                    )

                    // Home Screen Option
                    PickerOption(
                        icon = Icons.Default.Home,
                        label = "Home screen",
                        onClick = { onOptionSelected(1) }
                    )

                    // Lock Screen Option
                    PickerOption(
                        icon = Icons.Default.Settings,
                        label = "Lock screen",
                        onClick = { onOptionSelected(2) }
                    )

                    // Both Options
                    PickerOption(
                        icon = Icons.Default.Info,
                        label = "Home screen and lock screen",
                        onClick = { onOptionSelected(3) }
                    )
                }
            }
        }
    }

    @Composable
    fun PickerOption(
        icon: ImageVector,
        label: String,
        onClick: () -> Unit
    ) {
        androidx.compose.material3.Surface(
            onClick = onClick,
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF5E5E62),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(20.dp))
                Text(
                    text = label,
                    fontSize = 16.sp,
                    color = Color.Black,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }

    @Composable
    fun DailyUpdateConfirmationPopup(
        onDismiss: () -> Unit,
        onConfirm: () -> Unit,
        accentColor: Color
    ) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Daily Auto-Update", color = Color.White) },
            text = { 
                Text(
                    "To keep your calendar accurate, the app will automatically refresh the wallpaper once per day at midnight.\n\nThis only takes a moment and won't run continuously.\n\nContinue?",
                    color = Color(0xFFD1D1D6)
                ) 
            },
            confirmButton = {
                TextButton(onClick = onConfirm) {
                    Text("YES, ENABLE", color = accentColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("CANCEL", color = Color.Gray)
                }
            },
            containerColor = Color(0xFF1C1C1E),
            shape = RoundedCornerShape(16.dp)
        )
    }

    @Composable
    fun AboutScreen(onBack: () -> Unit, onPrivacyPolicyClick: () -> Unit, accentColor: Color) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A0A0A), Color(0xFF1A1A1A))
                    )
                )
        ) {
            // Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
                    .padding(top = 80.dp, bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // App Title
                Text(
                    text = "Live Dots",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = androidx.compose.ui.text.TextStyle(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White,
                                accentColor.copy(alpha = 0.9f)
                            )
                        )
                    ),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                Text(
                    text = "Year Calendar Wallpaper",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 32.dp)
                )
                
                // Info Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1C1C1E).copy(alpha = 0.6f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        InfoRow("Version", "1.0")
                        Spacer(modifier = Modifier.height(12.dp))
                        InfoRow("Developer", "zeno lab")
                        Spacer(modifier = Modifier.height(12.dp))
                        InfoRow("Contact", "raisawlon7@gmail.com")
                    }
                }
                
                // Description Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF1C1C1E).copy(alpha = 0.6f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "About",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Text(
                            text = "Live Dots is a beautiful year calendar live wallpaper that helps you visualize your year progress. Each day is represented as a dot, making it easy to see how much of the year has passed and how many days remain.",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.8f),
                            lineHeight = 20.sp
                        )
                    }
                }
                
                // Privacy Policy Button
                Button(
                    onClick = onPrivacyPolicyClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "Privacy Policy",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            
            // Back Button (rendered on top)
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .background(
                        Color.White.copy(alpha = 0.1f),
                        shape = androidx.compose.foundation.shape.CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
        }
    }
    
    @Composable
    fun InfoRow(label: String, value: String) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.6f)
            )
            Text(
                text = value,
                fontSize = 14.sp,
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
        }
    }

    @Composable
    fun PrivacyPolicyScreen(onBack: () -> Unit, accentColor: Color) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A0A0A), Color(0xFF1A1A1A))
                    )
                )
        ) {
            // Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
                    .padding(top = 80.dp, bottom = 32.dp)
            ) {
                Text(
                    text = "Privacy Policy",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
                
                Text(
                    text = "Information We Collect",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "Live Dots collects minimal information to function:\n\n• Wallpaper color preference (stored locally on your device)\n• Daily update preference (stored locally on your device)\n\nWe do NOT collect any personal information, analytics, or tracking data.",
                    fontSize = 14.sp,
                    color = Color.White.copy(0.8f),
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
                
                Text(
                    text = "How We Use Information",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "The information stored locally is used solely to:\n\n• Remember your chosen wallpaper color\n• Automatically update your wallpaper daily if enabled\n\nThis data never leaves your device.",
                    fontSize = 14.sp,
                    color = Color.White.copy(0.8f),
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
                
                Text(
                    text = "Data Sharing",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "We do NOT share any data with third parties. All preferences are stored locally on your device and are never transmitted to external servers.",
                    fontSize = 14.sp,
                    color = Color.White.copy(0.8f),
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
                
                Text(
                    text = "Permissions",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "The app requires the following permissions:\n\n• SET_WALLPAPER: To set your wallpaper\n• POST_NOTIFICATIONS: For daily wallpaper updates (optional)\n\nThese permissions are used only for their stated purposes.",
                    fontSize = 14.sp,
                    color = Color.White.copy(0.8f),
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
                
                Text(
                    text = "Contact Us",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "If you have questions about this Privacy Policy, please contact us at:\n\nraisawlon7@gmail.com",
                    fontSize = 14.sp,
                    color = Color.White.copy(0.8f),
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
                
                Text(
                    text = "Last updated: January 2026",
                    fontSize = 12.sp,
                    color = Color.White.copy(0.5f)
                )
            }
            
            // Back Button (rendered on top)
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .background(
                        Color.White.copy(alpha = 0.1f),
                        shape = androidx.compose.foundation.shape.CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
        }
    }

    /**
     * Sets a static wallpaper and schedules daily updates.
     * target: 1: Home, 2: Lock, 3: Both
     */
    private fun setStaticWallpaper(target: Int, accentColorHex: String) {
        try {
            // Save preference
            val prefs = getSharedPreferences("wallpaper_prefs", MODE_PRIVATE)
            prefs.edit().putInt("static_wallpaper_target", target).apply()

            // Get screen dimensions
            val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val displayMetrics = DisplayMetrics()
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                val windowMetrics = wm.currentWindowMetrics
                displayMetrics.widthPixels = windowMetrics.bounds.width()
                displayMetrics.heightPixels = windowMetrics.bounds.height()
            } else {
                @Suppress("DEPRECATION")
                wm.defaultDisplay.getMetrics(displayMetrics)
            }

            // Render and set immediately
            val bitmap = WallpaperRenderer.renderWallpaper(
                displayMetrics.widthPixels,
                displayMetrics.heightPixels,
                accentColorHex
            )

            val wallpaperManager = WallpaperManager.getInstance(this)
            if (target and 1 != 0) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                    wallpaperManager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                } else {
                    wallpaperManager.setBitmap(bitmap)
                }
            }
            if (target and 2 != 0) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                    wallpaperManager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
                }
            }

            // Record that we successfully updated today, so the background worker doesn't repeat it
            val now = java.util.Calendar.getInstance()
            val todayKey = "${now.get(java.util.Calendar.YEAR)}_${now.get(java.util.Calendar.DAY_OF_YEAR)}"
            prefs.edit().putString("last_update_day_key", todayKey).apply()

            // Schedule background updates
            scheduleDailyUpdates()

            Toast.makeText(this, "Wallpaper updated successfully!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to set wallpaper", Toast.LENGTH_SHORT).show()
        }
    }

    private fun scheduleDailyUpdates() {
        WorkScheduler.scheduleNextUpdate(this)
    }

    /**
     * Checks if a year is a leap year
     */
    private fun isLeapYear(year: Int): Boolean {
        return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    }
}