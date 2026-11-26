package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PrayerName
import com.example.data.repository.PrayerTimeCalculator
import com.example.ui.MainViewModel
import com.example.ui.navigation.Screen
import com.example.ui.theme.CairoArabicFamily
import com.example.ui.theme.EmeraldGreenPrimary
import com.example.ui.theme.IslamicGold

@Composable
fun PrayerTimesScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val schedule by viewModel.prayerSchedule.collectAsState()
    val isLoading by viewModel.isPrayerLoading.collectAsState()
    val errorMsg by viewModel.prayerErrorMessage.collectAsState()

    var showLocationDialog by remember { mutableStateOf(false) }
    var selectedCountry by remember { mutableStateOf<PrayerTimeCalculator.CountryOption?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var customCityInput by remember { mutableStateOf("") }

    BackHandler {
        viewModel.navigateBack()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("prayer_times_screen")
    ) {
        // Location & Next Prayer Header
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = EmeraldGreenPrimary
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable {
                                selectedCountry = null
                                searchQuery = ""
                                customCityInput = ""
                                showLocationDialog = true
                            }
                            .testTag("city_selector_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "الموقع",
                            tint = IslamicGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val cityLabel = schedule?.cityName ?: viewModel.prefs.prayerCityName
                        val countryLabel = schedule?.countryName ?: viewModel.prefs.prayerCountryNameAr
                        Text(
                            text = "$cityLabel، $countryLabel",
                            fontFamily = CairoArabicFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "تغيير الدولة والمدينة",
                            tint = Color.White
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { viewModel.refreshPrayerScheduleOnline() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("refresh_prayer_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = IslamicGold,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "تحديث المواقيت",
                                    tint = Color.White
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { viewModel.navigateTo(Screen.Qibla) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Explore,
                                contentDescription = null,
                                tint = IslamicGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "القبلة",
                                fontFamily = CairoArabicFamily,
                                fontSize = 12.sp,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                schedule?.let { s ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.2f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (s.isOnlineVerified) Icons.Default.Verified else Icons.Default.Public,
                                contentDescription = null,
                                tint = IslamicGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (s.isOnlineVerified) {
                                    "مواقيت مدققة رسمياً • ${s.timeZoneId}"
                                } else {
                                    "حساب فلكي دقيق • ${s.timeZoneId}"
                                },
                                fontFamily = CairoArabicFamily,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "الصلاة القادمة: صلاة ${s.nextPrayer.ar} (${s.nextPrayerTime})",
                        fontFamily = CairoArabicFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.95f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = s.timeToNext,
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = IslamicGold
                    )
                }

                if (!errorMsg.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "تم عرض الحساب الفلكي المحلي (${errorMsg})",
                        fontFamily = CairoArabicFamily,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Daily Prayer Cards
        schedule?.let { s ->
            val prayerRows = listOf(
                Triple("صلاة الفجر", s.fajr, s.nextPrayer == PrayerName.FAJR),
                Triple("الشروق", s.sunrise, s.nextPrayer == PrayerName.SUNRISE),
                Triple("صلاة الظهر", s.dhuhr, s.nextPrayer == PrayerName.DHUHR),
                Triple("صلاة العصر", s.asr, s.nextPrayer == PrayerName.ASR),
                Triple("صلاة المغرب", s.maghrib, s.nextPrayer == PrayerName.MAGHRIB),
                Triple("صلاة العشاء", s.isha, s.nextPrayer == PrayerName.ISHA)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(prayerRows) { (prayerTitle, prayerTime, isNext) ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prayer_card_$prayerTitle"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isNext) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isNext) 2.dp else 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isNext) EmeraldGreenPrimary else MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AccessTime,
                                            contentDescription = null,
                                            tint = if (isNext) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Text(
                                    text = prayerTitle,
                                    fontFamily = CairoArabicFamily,
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 16.sp,
                                    color = if (isNext) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isNext) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = EmeraldGreenPrimary,
                                        modifier = Modifier.padding(end = 10.dp)
                                    ) {
                                        Text(
                                            text = "القادمة",
                                            fontFamily = CairoArabicFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = prayerTime,
                                    fontFamily = CairoArabicFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = if (isNext) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Two-step Country -> City Selection Dialog
    if (showLocationDialog) {
        val currentCountry = selectedCountry
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = {
                if (currentCountry == null) {
                    Text(
                        text = "اختر الدولة",
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                selectedCountry = null
                                searchQuery = ""
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "العودة للدول"
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "مدن ${currentCountry.nameAr}",
                            fontFamily = CairoArabicFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = if (currentCountry == null) "ابحث عن دولة..." else "ابحث عن مدينة...",
                                fontFamily = CairoArabicFamily,
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    if (currentCountry == null) {
                        val filteredCountries = viewModel.prayerCalculator.countries.filter { c ->
                            searchQuery.isBlank() ||
                                c.nameAr.contains(searchQuery.trim(), ignoreCase = true) ||
                                c.nameEn.contains(searchQuery.trim(), ignoreCase = true)
                        }
                        LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                            items(filteredCountries) { country ->
                                val isSelectedCountry = viewModel.prefs.prayerCountryNameAr == country.nameAr
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            selectedCountry = country
                                            searchQuery = ""
                                            customCityInput = ""
                                        }
                                        .padding(vertical = 8.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = country.nameAr,
                                            fontFamily = CairoArabicFamily,
                                            fontWeight = if (isSelectedCountry) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelectedCountry) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${country.nameEn} • ${country.cities.size} مدينة",
                                            fontFamily = CairoArabicFamily,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ArrowBackIosNew,
                                        contentDescription = "عرض المدن",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            }
                        }
                    } else {
                        val filteredCities = currentCountry.cities.filter { city ->
                            searchQuery.isBlank() ||
                                city.nameAr.contains(searchQuery.trim(), ignoreCase = true) ||
                                city.nameEn.contains(searchQuery.trim(), ignoreCase = true)
                        }
                        LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                            items(filteredCities) { city ->
                                val isSelected = viewModel.prefs.prayerCityName == city.nameAr &&
                                    viewModel.prefs.prayerCountryNameAr == currentCountry.nameAr
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            viewModel.selectCountryAndCity(currentCountry, city)
                                            showLocationDialog = false
                                        }
                                        .padding(vertical = 8.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = city.nameAr,
                                            fontFamily = CairoArabicFamily,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = city.nameEn,
                                            fontFamily = CairoArabicFamily,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "محددة",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "أو أدخل أي مدينة أخرى في ${currentCountry.nameAr}:",
                            fontFamily = CairoArabicFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customCityInput,
                                onValueChange = { customCityInput = it },
                                placeholder = {
                                    Text(
                                        text = "اسم المدينة بالإنجليزية أو العربية",
                                        fontFamily = CairoArabicFamily,
                                        fontSize = 11.sp
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (customCityInput.isNotBlank()) {
                                        viewModel.selectCustomCountryAndCity(currentCountry, customCityInput)
                                        showLocationDialog = false
                                    }
                                },
                                enabled = customCityInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldGreenPrimary,
                                    contentColor = Color.White,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("تحديد", fontFamily = CairoArabicFamily, fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLocationDialog = false }) {
                    Text("إغلاق", fontFamily = CairoArabicFamily)
                }
            }
        )
    }
}

