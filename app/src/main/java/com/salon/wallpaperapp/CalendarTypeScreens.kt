package com.salon.wallpaperapp

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private fun iconFor(type: CalendarType): ImageVector = when (type) {
    CalendarType.YEAR -> Icons.Filled.CalendarMonth
    CalendarType.LIFESPAN -> Icons.Filled.HourglassBottom
    CalendarType.GOAL -> Icons.Filled.Flag
    CalendarType.RELATIONSHIP -> Icons.Filled.Favorite
    CalendarType.BIRTHDAY -> Icons.Filled.Cake
}

/** Card list letting the user pick which countdown/progress calendar to display. */
@Composable
fun CalendarTypeListScreen(
    currentType: CalendarType,
    accentColor: Color,
    onBack: () -> Unit,
    onSelectType: (CalendarType) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0A0A), Color(0xFF1A1A1A))
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Calendar Type",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Text(
            text = "Choose what your wallpaper counts down",
            fontSize = 14.sp,
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.padding(start = 52.dp, top = 4.dp, bottom = 20.dp)
        )

        CalendarType.entries.forEach { type ->
            val isSelected = type == currentType
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) accentColor else Color.White.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(18.dp)
                    ),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E).copy(alpha = 0.6f)),
                shape = RoundedCornerShape(18.dp),
                onClick = { onSelectType(type) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(accentColor.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = iconFor(type), contentDescription = null, tint = accentColor)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = type.displayName,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = type.description,
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Selected",
                            tint = accentColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * Configuration form for whichever [CalendarType] the user tapped. [YEAR] needs no
 * input, so [CalendarTypeListScreen] saves it directly and never opens this screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarTypeConfigScreen(
    type: CalendarType,
    accentColor: Color,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences(CalendarCalculator.PREFS_NAME, Context.MODE_PRIVATE) }
    val now = System.currentTimeMillis()

    var goalTitle by remember {
        mutableStateOf(prefs.getString(CalendarCalculator.KEY_GOAL_TITLE, "") ?: "")
    }
    var goalTargetMillis by remember {
        mutableStateOf(prefs.getLong(CalendarCalculator.KEY_GOAL_TARGET_MILLIS, now + 30L * 24 * 60 * 60 * 1000))
    }

    var relationshipTitle by remember {
        mutableStateOf(prefs.getString(CalendarCalculator.KEY_RELATIONSHIP_TITLE, "") ?: "")
    }
    var relationshipStartMillis by remember {
        mutableStateOf(prefs.getLong(CalendarCalculator.KEY_RELATIONSHIP_START_MILLIS, now))
    }

    var birthdayMillis by remember {
        mutableStateOf(prefs.getLong(CalendarCalculator.KEY_BIRTHDAY_MILLIS, now))
    }

    var lifespanBirthMillis by remember {
        mutableStateOf(prefs.getLong(CalendarCalculator.KEY_LIFESPAN_BIRTH_MILLIS, now))
    }
    var lifespanExpectancyYears by remember {
        mutableStateOf(prefs.getInt(CalendarCalculator.KEY_LIFESPAN_EXPECTANCY_YEARS, 80))
    }

    val canSave = when (type) {
        CalendarType.GOAL -> goalTitle.isNotBlank()
        CalendarType.RELATIONSHIP -> true
        CalendarType.BIRTHDAY -> true
        CalendarType.LIFESPAN -> true
        CalendarType.YEAR -> true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0A0A), Color(0xFF1A1A1A))
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = type.displayName,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        when (type) {
            CalendarType.GOAL -> {
                LabeledTextField(
                    label = "Event name",
                    value = goalTitle,
                    onValueChange = { goalTitle = it },
                    placeholder = "e.g. New York City Marathon",
                    accentColor = accentColor
                )
                Spacer(modifier = Modifier.height(16.dp))
                DatePickerField(
                    label = "Target date",
                    selectedMillis = goalTargetMillis,
                    accentColor = accentColor,
                    onDateSelected = { goalTargetMillis = it }
                )
            }

            CalendarType.RELATIONSHIP -> {
                LabeledTextField(
                    label = "Label",
                    value = relationshipTitle,
                    onValueChange = { relationshipTitle = it },
                    placeholder = "e.g. Together",
                    accentColor = accentColor
                )
                Spacer(modifier = Modifier.height(16.dp))
                DatePickerField(
                    label = "Anniversary / start date",
                    selectedMillis = relationshipStartMillis,
                    accentColor = accentColor,
                    onDateSelected = { relationshipStartMillis = it }
                )
            }

            CalendarType.BIRTHDAY -> {
                DatePickerField(
                    label = "Birth date",
                    selectedMillis = birthdayMillis,
                    accentColor = accentColor,
                    onDateSelected = { birthdayMillis = it }
                )
            }

            CalendarType.LIFESPAN -> {
                DatePickerField(
                    label = "Birth date",
                    selectedMillis = lifespanBirthMillis,
                    accentColor = accentColor,
                    onDateSelected = { lifespanBirthMillis = it }
                )
                Spacer(modifier = Modifier.height(16.dp))
                StepperField(
                    label = "Life expectancy (years)",
                    value = lifespanExpectancyYears,
                    range = 40..100,
                    accentColor = accentColor,
                    onValueChange = { lifespanExpectancyYears = it }
                )
            }

            CalendarType.YEAR -> {
                Text(
                    text = "The Year calendar needs no setup.",
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                val editor = prefs.edit()
                editor.putString(CalendarCalculator.KEY_CALENDAR_TYPE, type.key)
                when (type) {
                    CalendarType.GOAL -> {
                        editor.putString(CalendarCalculator.KEY_GOAL_TITLE, goalTitle.ifBlank { "Goal" })
                        editor.putLong(CalendarCalculator.KEY_GOAL_START_MILLIS, System.currentTimeMillis())
                        editor.putLong(CalendarCalculator.KEY_GOAL_TARGET_MILLIS, goalTargetMillis)
                    }
                    CalendarType.RELATIONSHIP -> {
                        editor.putString(
                            CalendarCalculator.KEY_RELATIONSHIP_TITLE,
                            relationshipTitle.ifBlank { "Together" }
                        )
                        editor.putLong(CalendarCalculator.KEY_RELATIONSHIP_START_MILLIS, relationshipStartMillis)
                    }
                    CalendarType.BIRTHDAY -> {
                        editor.putLong(CalendarCalculator.KEY_BIRTHDAY_MILLIS, birthdayMillis)
                    }
                    CalendarType.LIFESPAN -> {
                        editor.putLong(CalendarCalculator.KEY_LIFESPAN_BIRTH_MILLIS, lifespanBirthMillis)
                        editor.putInt(CalendarCalculator.KEY_LIFESPAN_EXPECTANCY_YEARS, lifespanExpectancyYears)
                    }
                    CalendarType.YEAR -> {}
                }
                editor.apply()
                onSave()
            },
            enabled = canSave,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Save", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun LabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    accentColor: Color
) {
    Column {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFAAAAAA),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = Color.White.copy(alpha = 0.4f)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = accentColor,
                unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                cursorColor = accentColor
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerField(
    label: String,
    selectedMillis: Long,
    accentColor: Color,
    onDateSelected: (Long) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val formatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    Column {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFAAAAAA),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(12.dp),
            onClick = { showDialog = true }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = formatter.format(java.util.Date(selectedMillis)), color = Color.White, fontSize = 16.sp)
                Icon(imageVector = Icons.Filled.CalendarMonth, contentDescription = null, tint = accentColor)
            }
        }
    }

    if (showDialog) {
        val state = rememberDatePickerState(initialSelectedDateMillis = selectedMillis)
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onDateSelected(it) }
                    showDialog = false
                }) {
                    Text("OK", color = accentColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun StepperField(
    label: String,
    value: Int,
    range: IntRange,
    accentColor: Color,
    onValueChange: (Int) -> Unit
) {
    Column {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFAAAAAA),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { if (value - 1 >= range.first) onValueChange(value - 1) }) {
                Icon(imageVector = Icons.Filled.Remove, contentDescription = "Decrease", tint = accentColor)
            }
            Text(text = "$value", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = { if (value + 1 <= range.last) onValueChange(value + 1) }) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = "Increase", tint = accentColor)
            }
        }
    }
}
