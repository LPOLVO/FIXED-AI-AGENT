package com.example.data.repository

import com.example.data.model.IslamicCalendarDay
import com.example.data.model.PrayerName
import com.example.data.model.PrayerSchedule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * Country -> City verified Prayer Time & Hijri Calculation Engine.
 * Supports online verified timings (AlAdhan API by city, country & official national method)
 * plus accurate astronomical calculations using each city's official IANA timezone and solar angles.
 */
class PrayerTimeCalculator {

    data class CityCoordinate(
        val nameAr: String,
        val nameEn: String,
        val latitude: Double,
        val longitude: Double,
        val timezoneOffset: Double,
        val timeZoneId: String = "Asia/Riyadh"
    )

    data class CountryOption(
        val code: String,
        val nameAr: String,
        val nameEn: String,
        val methodId: Int,
        val defaultTimeZoneId: String,
        val fajrAngle: Double,
        val ishaAngle: Double,
        val ishaIntervalMinutes: Int? = null,
        val cities: List<CityCoordinate>
    )

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    val countries: List<CountryOption> = listOf(
        CountryOption(
            code = "MA",
            nameAr = "المغرب",
            nameEn = "Morocco",
            methodId = 21, // Ministry of Habous and Islamic Affairs, Morocco
            defaultTimeZoneId = "Africa/Casablanca",
            fajrAngle = 19.0,
            ishaAngle = 17.0,
            cities = listOf(
                CityCoordinate("الدار البيضاء", "Casablanca", 33.5731, -7.5898, 1.0, "Africa/Casablanca"),
                CityCoordinate("الرباط", "Rabat", 34.0209, -6.8416, 1.0, "Africa/Casablanca"),
                CityCoordinate("مراكش", "Marrakesh", 31.6295, -7.9811, 1.0, "Africa/Casablanca"),
                CityCoordinate("فاس", "Fes", 34.0181, -5.0078, 1.0, "Africa/Casablanca"),
                CityCoordinate("طنجة", "Tangier", 35.7595, -5.8340, 1.0, "Africa/Casablanca"),
                CityCoordinate("أكادير", "Agadir", 30.4278, -9.5981, 1.0, "Africa/Casablanca"),
                CityCoordinate("مكناس", "Meknes", 33.8935, -5.5473, 1.0, "Africa/Casablanca"),
                CityCoordinate("وجدة", "Oujda", 34.6814, -1.9086, 1.0, "Africa/Casablanca"),
                CityCoordinate("تطوان", "Tetouan", 35.5889, -5.3626, 1.0, "Africa/Casablanca"),
                CityCoordinate("القنيطرة", "Kenitra", 34.2610, -6.5802, 1.0, "Africa/Casablanca"),
                CityCoordinate("آسفي", "Safi", 32.2994, -9.2372, 1.0, "Africa/Casablanca"),
                CityCoordinate("بني ملال", "Beni Mellal", 32.3373, -6.3498, 1.0, "Africa/Casablanca"),
                CityCoordinate("الناظور", "Nador", 35.1681, -2.9335, 1.0, "Africa/Casablanca"),
                CityCoordinate("العيون", "Laayoune", 27.1536, -13.2033, 1.0, "Africa/Casablanca"),
                CityCoordinate("تازة", "Taza", 34.2100, -4.0100, 1.0, "Africa/Casablanca")
            )
        ),
        CountryOption(
            code = "SA",
            nameAr = "المملكة العربية السعودية",
            nameEn = "Saudi Arabia",
            methodId = 4, // Umm al-Qura University, Makkah
            defaultTimeZoneId = "Asia/Riyadh",
            fajrAngle = 18.5,
            ishaAngle = 0.0,
            ishaIntervalMinutes = 90,
            cities = listOf(
                CityCoordinate("مكة المكرمة", "Makkah", 21.4225, 39.8262, 3.0, "Asia/Riyadh"),
                CityCoordinate("المدينة المنورة", "Madinah", 24.4686, 39.6142, 3.0, "Asia/Riyadh"),
                CityCoordinate("الرياض", "Riyadh", 24.7136, 46.6753, 3.0, "Asia/Riyadh"),
                CityCoordinate("جدة", "Jeddah", 21.5433, 39.1728, 3.0, "Asia/Riyadh"),
                CityCoordinate("الدمام", "Dammam", 26.4207, 50.0888, 3.0, "Asia/Riyadh"),
                CityCoordinate("الطائف", "Taif", 21.2854, 40.4262, 3.0, "Asia/Riyadh"),
                CityCoordinate("أبها", "Abha", 18.2164, 42.5053, 3.0, "Asia/Riyadh"),
                CityCoordinate("تبوك", "Tabuk", 28.3838, 36.5550, 3.0, "Asia/Riyadh")
            )
        ),
        CountryOption(
            code = "EG",
            nameAr = "مصر",
            nameEn = "Egypt",
            methodId = 5, // Egyptian General Authority of Survey
            defaultTimeZoneId = "Africa/Cairo",
            fajrAngle = 19.5,
            ishaAngle = 17.5,
            cities = listOf(
                CityCoordinate("القاهرة", "Cairo", 30.0444, 31.2357, 2.0, "Africa/Cairo"),
                CityCoordinate("الإسكندرية", "Alexandria", 31.2001, 29.9187, 2.0, "Africa/Cairo"),
                CityCoordinate("الجيزة", "Giza", 30.0131, 31.2089, 2.0, "Africa/Cairo"),
                CityCoordinate("المنصورة", "Mansoura", 31.0409, 31.3785, 2.0, "Africa/Cairo"),
                CityCoordinate("طنطا", "Tanta", 30.7865, 31.0004, 2.0, "Africa/Cairo"),
                CityCoordinate("أسوان", "Aswan", 24.0889, 32.8998, 2.0, "Africa/Cairo"),
                CityCoordinate("أسيوط", "Asyut", 27.1809, 31.1837, 2.0, "Africa/Cairo")
            )
        ),
        CountryOption(
            code = "AE",
            nameAr = "الإمارات",
            nameEn = "United Arab Emirates",
            methodId = 16, // Dubai
            defaultTimeZoneId = "Asia/Dubai",
            fajrAngle = 18.2,
            ishaAngle = 18.2,
            cities = listOf(
                CityCoordinate("دبي", "Dubai", 25.2048, 55.2708, 4.0, "Asia/Dubai"),
                CityCoordinate("أبوظبي", "Abu Dhabi", 24.4539, 54.3773, 4.0, "Asia/Dubai"),
                CityCoordinate("الشارقة", "Sharjah", 25.3463, 55.4209, 4.0, "Asia/Dubai"),
                CityCoordinate("العين", "Al Ain", 24.1302, 55.8023, 4.0, "Asia/Dubai")
            )
        ),
        CountryOption(
            code = "DZ",
            nameAr = "الجزائر",
            nameEn = "Algeria",
            methodId = 19, // Algeria Ministry
            defaultTimeZoneId = "Africa/Algiers",
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            cities = listOf(
                CityCoordinate("الجزائر", "Algiers", 36.7538, 3.0588, 1.0, "Africa/Algiers"),
                CityCoordinate("وهران", "Oran", 35.6969, -0.6331, 1.0, "Africa/Algiers"),
                CityCoordinate("قسنطينة", "Constantine", 36.3650, 6.6147, 1.0, "Africa/Algiers"),
                CityCoordinate("عنابة", "Annaba", 36.9000, 7.7667, 1.0, "Africa/Algiers"),
                CityCoordinate("تلمسان", "Tlemcen", 34.8783, -1.3150, 1.0, "Africa/Algiers")
            )
        ),
        CountryOption(
            code = "TN",
            nameAr = "تونس",
            nameEn = "Tunisia",
            methodId = 18, // Tunisia Ministry
            defaultTimeZoneId = "Africa/Tunis",
            fajrAngle = 18.0,
            ishaAngle = 18.0,
            cities = listOf(
                CityCoordinate("تونس", "Tunis", 36.8065, 10.1815, 1.0, "Africa/Tunis"),
                CityCoordinate("صفاقس", "Sfax", 34.7406, 10.7603, 1.0, "Africa/Tunis"),
                CityCoordinate("سوسة", "Sousse", 35.8256, 10.6084, 1.0, "Africa/Tunis"),
                CityCoordinate("القيروان", "Kairouan", 35.6781, 10.0963, 1.0, "Africa/Tunis")
            )
        ),
        CountryOption(
            code = "JO",
            nameAr = "الأردن",
            nameEn = "Jordan",
            methodId = 23, // Ministry of Awqaf, Jordan
            defaultTimeZoneId = "Asia/Amman",
            fajrAngle = 18.0,
            ishaAngle = 18.0,
            cities = listOf(
                CityCoordinate("عمّان", "Amman", 31.9454, 35.9284, 3.0, "Asia/Amman"),
                CityCoordinate("إربد", "Irbid", 32.5568, 35.8469, 3.0, "Asia/Amman"),
                CityCoordinate("الزرقاء", "Zarqa", 32.0728, 36.0880, 3.0, "Asia/Amman"),
                CityCoordinate("العقبة", "Aqaba", 29.5321, 35.0063, 3.0, "Asia/Amman")
            )
        ),
        CountryOption(
            code = "PS",
            nameAr = "فلسطين",
            nameEn = "Palestine",
            methodId = 3,
            defaultTimeZoneId = "Asia/Jerusalem",
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            cities = listOf(
                CityCoordinate("القدس الشريف", "Jerusalem", 31.7683, 35.2137, 2.0, "Asia/Jerusalem"),
                CityCoordinate("غزة", "Gaza", 31.5017, 34.4668, 2.0, "Asia/Gaza"),
                CityCoordinate("رام الله", "Ramallah", 31.9038, 35.2034, 2.0, "Asia/Hebron"),
                CityCoordinate("نابلس", "Nablus", 32.2211, 35.2544, 2.0, "Asia/Hebron"),
                CityCoordinate("الخليل", "Hebron", 31.5326, 35.0998, 2.0, "Asia/Hebron")
            )
        ),
        CountryOption(
            code = "KW",
            nameAr = "الكويت",
            nameEn = "Kuwait",
            methodId = 9,
            defaultTimeZoneId = "Asia/Kuwait",
            fajrAngle = 18.0,
            ishaAngle = 17.5,
            cities = listOf(
                CityCoordinate("مدينة الكويت", "Kuwait City", 29.3759, 47.9774, 3.0, "Asia/Kuwait"),
                CityCoordinate("حولي", "Hawalli", 29.3328, 48.0286, 3.0, "Asia/Kuwait"),
                CityCoordinate("الأحمدي", "Al Ahmadi", 29.0769, 48.0838, 3.0, "Asia/Kuwait")
            )
        ),
        CountryOption(
            code = "QA",
            nameAr = "قطر",
            nameEn = "Qatar",
            methodId = 10,
            defaultTimeZoneId = "Asia/Qatar",
            fajrAngle = 18.0,
            ishaAngle = 0.0,
            ishaIntervalMinutes = 90,
            cities = listOf(
                CityCoordinate("الدوحة", "Doha", 25.2854, 51.5310, 3.0, "Asia/Qatar"),
                CityCoordinate("الوكرة", "Al Wakrah", 25.1659, 51.5976, 3.0, "Asia/Qatar"),
                CityCoordinate("الخور", "Al Khor", 25.6804, 51.4969, 3.0, "Asia/Qatar")
            )
        ),
        CountryOption(
            code = "BH",
            nameAr = "البحرين",
            nameEn = "Bahrain",
            methodId = 8,
            defaultTimeZoneId = "Asia/Bahrain",
            fajrAngle = 19.5,
            ishaAngle = 0.0,
            ishaIntervalMinutes = 90,
            cities = listOf(
                CityCoordinate("المنامة", "Manama", 26.2285, 50.5860, 3.0, "Asia/Bahrain"),
                CityCoordinate("المحرق", "Muharraq", 26.2572, 50.6119, 3.0, "Asia/Bahrain")
            )
        ),
        CountryOption(
            code = "OM",
            nameAr = "عُمان",
            nameEn = "Oman",
            methodId = 8,
            defaultTimeZoneId = "Asia/Muscat",
            fajrAngle = 18.0,
            ishaAngle = 18.0,
            cities = listOf(
                CityCoordinate("مسقط", "Muscat", 23.5880, 58.3829, 4.0, "Asia/Muscat"),
                CityCoordinate("صلالة", "Salalah", 17.0151, 54.0924, 4.0, "Asia/Muscat"),
                CityCoordinate("صحار", "Sohar", 24.3643, 56.7468, 4.0, "Asia/Muscat")
            )
        ),
        CountryOption(
            code = "IQ",
            nameAr = "العراق",
            nameEn = "Iraq",
            methodId = 3,
            defaultTimeZoneId = "Asia/Baghdad",
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            cities = listOf(
                CityCoordinate("بغداد", "Baghdad", 33.3152, 44.3661, 3.0, "Asia/Baghdad"),
                CityCoordinate("البصرة", "Basra", 30.5085, 47.7804, 3.0, "Asia/Baghdad"),
                CityCoordinate("أربيل", "Erbil", 36.1911, 44.0092, 3.0, "Asia/Baghdad"),
                CityCoordinate("الموصل", "Mosul", 36.3350, 43.1189, 3.0, "Asia/Baghdad")
            )
        ),
        CountryOption(
            code = "SY",
            nameAr = "سوريا",
            nameEn = "Syria",
            methodId = 3,
            defaultTimeZoneId = "Asia/Damascus",
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            cities = listOf(
                CityCoordinate("دمشق", "Damascus", 33.5138, 36.2765, 3.0, "Asia/Damascus"),
                CityCoordinate("حلب", "Aleppo", 36.2021, 37.1343, 3.0, "Asia/Damascus"),
                CityCoordinate("حمص", "Homs", 34.7324, 36.7137, 3.0, "Asia/Damascus")
            )
        ),
        CountryOption(
            code = "LB",
            nameAr = "لبنان",
            nameEn = "Lebanon",
            methodId = 3,
            defaultTimeZoneId = "Asia/Beirut",
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            cities = listOf(
                CityCoordinate("بيروت", "Beirut", 33.8938, 35.5018, 2.0, "Asia/Beirut"),
                CityCoordinate("طرابلس", "Tripoli", 34.4367, 35.8497, 2.0, "Asia/Beirut"),
                CityCoordinate("صيدا", "Sidon", 33.5572, 35.3729, 2.0, "Asia/Beirut")
            )
        ),
        CountryOption(
            code = "LY",
            nameAr = "ليبيا",
            nameEn = "Libya",
            methodId = 3,
            defaultTimeZoneId = "Africa/Tripoli",
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            cities = listOf(
                CityCoordinate("طرابلس", "Tripoli", 32.8872, 13.1913, 2.0, "Africa/Tripoli"),
                CityCoordinate("بنغازي", "Benghazi", 32.1167, 20.0667, 2.0, "Africa/Tripoli"),
                CityCoordinate("مصراتة", "Misrata", 32.3754, 15.0925, 2.0, "Africa/Tripoli")
            )
        ),
        CountryOption(
            code = "SD",
            nameAr = "السودان",
            nameEn = "Sudan",
            methodId = 5,
            defaultTimeZoneId = "Africa/Khartoum",
            fajrAngle = 19.5,
            ishaAngle = 17.5,
            cities = listOf(
                CityCoordinate("الخرطوم", "Khartoum", 15.5007, 32.5599, 2.0, "Africa/Khartoum"),
                CityCoordinate("أم درمان", "Omdurman", 15.6445, 32.4777, 2.0, "Africa/Khartoum"),
                CityCoordinate("بورتسودان", "Port Sudan", 19.6175, 37.2164, 2.0, "Africa/Khartoum")
            )
        ),
        CountryOption(
            code = "MR",
            nameAr = "موريتانيا",
            nameEn = "Mauritania",
            methodId = 3,
            defaultTimeZoneId = "Africa/Nouakchott",
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            cities = listOf(
                CityCoordinate("نواكشوط", "Nouakchott", 18.0735, -15.9582, 0.0, "Africa/Nouakchott"),
                CityCoordinate("نواذيبو", "Nouadhibou", 20.9310, -17.0347, 0.0, "Africa/Nouakchott")
            )
        ),
        CountryOption(
            code = "YE",
            nameAr = "اليمن",
            nameEn = "Yemen",
            methodId = 3,
            defaultTimeZoneId = "Asia/Aden",
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            cities = listOf(
                CityCoordinate("صنعاء", "Sanaa", 15.3694, 44.1910, 3.0, "Asia/Aden"),
                CityCoordinate("عدن", "Aden", 12.7855, 45.0187, 3.0, "Asia/Aden"),
                CityCoordinate("تعز", "Taiz", 13.5789, 44.0219, 3.0, "Asia/Aden")
            )
        ),
        CountryOption(
            code = "TR",
            nameAr = "تركيا",
            nameEn = "Turkey",
            methodId = 13, // Diyanet
            defaultTimeZoneId = "Europe/Istanbul",
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            cities = listOf(
                CityCoordinate("إسطنبول", "Istanbul", 41.0082, 28.9784, 3.0, "Europe/Istanbul"),
                CityCoordinate("أنقرة", "Ankara", 39.9334, 32.8597, 3.0, "Europe/Istanbul"),
                CityCoordinate("إزمير", "Izmir", 38.4237, 27.1428, 3.0, "Europe/Istanbul"),
                CityCoordinate("قونية", "Konya", 37.8746, 32.4932, 3.0, "Europe/Istanbul")
            )
        ),
        CountryOption(
            code = "FR",
            nameAr = "فرنسا",
            nameEn = "France",
            methodId = 12, // UOIF
            defaultTimeZoneId = "Europe/Paris",
            fajrAngle = 12.0,
            ishaAngle = 12.0,
            cities = listOf(
                CityCoordinate("باريس", "Paris", 48.8566, 2.3522, 1.0, "Europe/Paris"),
                CityCoordinate("مرسيليا", "Marseille", 43.2965, 5.3698, 1.0, "Europe/Paris"),
                CityCoordinate("ليون", "Lyon", 45.7640, 4.8357, 1.0, "Europe/Paris"),
                CityCoordinate("تولوز", "Toulouse", 43.6047, 1.4442, 1.0, "Europe/Paris")
            )
        ),
        CountryOption(
            code = "GB",
            nameAr = "بريطانيا",
            nameEn = "United Kingdom",
            methodId = 3,
            defaultTimeZoneId = "Europe/London",
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            cities = listOf(
                CityCoordinate("لندن", "London", 51.5074, -0.1278, 0.0, "Europe/London"),
                CityCoordinate("برمنغهام", "Birmingham", 52.4862, -1.8904, 0.0, "Europe/London"),
                CityCoordinate("مانشستر", "Manchester", 53.4808, -2.2426, 0.0, "Europe/London")
            )
        ),
        CountryOption(
            code = "DE",
            nameAr = "ألمانيا",
            nameEn = "Germany",
            methodId = 3,
            defaultTimeZoneId = "Europe/Berlin",
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            cities = listOf(
                CityCoordinate("برلين", "Berlin", 52.5200, 13.4050, 1.0, "Europe/Berlin"),
                CityCoordinate("ميونخ", "Munich", 48.1351, 11.5820, 1.0, "Europe/Berlin"),
                CityCoordinate("فرانكفورت", "Frankfurt", 50.1109, 8.6821, 1.0, "Europe/Berlin")
            )
        ),
        CountryOption(
            code = "ES",
            nameAr = "إسبانيا",
            nameEn = "Spain",
            methodId = 3,
            defaultTimeZoneId = "Europe/Madrid",
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            cities = listOf(
                CityCoordinate("مدريد", "Madrid", 40.4168, -3.7038, 1.0, "Europe/Madrid"),
                CityCoordinate("برشلونة", "Barcelona", 41.3874, 2.1686, 1.0, "Europe/Madrid"),
                CityCoordinate("غرناطة", "Granada", 37.1773, -3.5986, 1.0, "Europe/Madrid"),
                CityCoordinate("إشبيلية", "Seville", 37.3891, -5.9845, 1.0, "Europe/Madrid")
            )
        ),
        CountryOption(
            code = "US",
            nameAr = "الولايات المتحدة",
            nameEn = "United States",
            methodId = 2, // ISNA
            defaultTimeZoneId = "America/New_York",
            fajrAngle = 15.0,
            ishaAngle = 15.0,
            cities = listOf(
                CityCoordinate("نيويورك", "New York", 40.7128, -74.0060, -5.0, "America/New_York"),
                CityCoordinate("شيكاغو", "Chicago", 41.8781, -87.6298, -6.0, "America/Chicago"),
                CityCoordinate("هيوستن", "Houston", 29.7604, -95.3698, -6.0, "America/Chicago"),
                CityCoordinate("لوس أنجلوس", "Los Angeles", 34.0522, -118.2437, -8.0, "America/Los_Angeles")
            )
        ),
        CountryOption(
            code = "CA",
            nameAr = "كندا",
            nameEn = "Canada",
            methodId = 2, // ISNA
            defaultTimeZoneId = "America/Toronto",
            fajrAngle = 15.0,
            ishaAngle = 15.0,
            cities = listOf(
                CityCoordinate("تورونتو", "Toronto", 43.6532, -79.3832, -5.0, "America/Toronto"),
                CityCoordinate("مونتريال", "Montreal", 45.5017, -73.5673, -5.0, "America/Toronto"),
                CityCoordinate("أوتاوا", "Ottawa", 45.4215, -75.6972, -5.0, "America/Toronto")
            )
        ),
        CountryOption(
            code = "ID",
            nameAr = "إندونيسيا",
            nameEn = "Indonesia",
            methodId = 20, // Kemenag
            defaultTimeZoneId = "Asia/Jakarta",
            fajrAngle = 20.0,
            ishaAngle = 18.0,
            cities = listOf(
                CityCoordinate("جاكرتا", "Jakarta", -6.2088, 106.8456, 7.0, "Asia/Jakarta"),
                CityCoordinate("سورابايا", "Surabaya", -7.2575, 112.7521, 7.0, "Asia/Jakarta"),
                CityCoordinate("باندونغ", "Bandung", -6.9175, 107.6191, 7.0, "Asia/Jakarta")
            )
        ),
        CountryOption(
            code = "MY",
            nameAr = "ماليزيا",
            nameEn = "Malaysia",
            methodId = 17, // JAKIM
            defaultTimeZoneId = "Asia/Kuala_Lumpur",
            fajrAngle = 20.0,
            ishaAngle = 18.0,
            cities = listOf(
                CityCoordinate("كوالالمبور", "Kuala Lumpur", 3.1390, 101.6869, 8.0, "Asia/Kuala_Lumpur"),
                CityCoordinate("بينانغ", "Penang", 5.4141, 100.3288, 8.0, "Asia/Kuala_Lumpur")
            )
        )
    )

    val popularCities: List<CityCoordinate> = countries.flatMap { it.cities }

    fun findCountryByMethodOrName(countryNameAr: String, methodId: Int): CountryOption? {
        return countries.find { it.nameAr == countryNameAr || it.nameEn.equals(countryNameAr, ignoreCase = true) }
            ?: countries.find { it.methodId == methodId }
    }

    // Kaaba Coordinates
    val KAABA_LAT = 21.4225
    val KAABA_LNG = 39.8262

    /**
     * Calculates Qibla direction in degrees clockwise from True North (0-360)
     */
    fun calculateQibla(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lng1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lng2 = Math.toRadians(KAABA_LNG)

        val deltaLng = lng2 - lng1
        val y = sin(deltaLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLng)

        var qibla = Math.toDegrees(atan2(y, x))
        qibla = (qibla + 360) % 360
        return qibla
    }

    /**
     * Fetch official verified prayer times for Country + City from AlAdhan API.
     */
    suspend fun fetchOnlinePrayerTimes(
        cityEn: String,
        countryEn: String,
        cityAr: String,
        countryAr: String,
        methodId: Int,
        fallbackTimeZoneId: String
    ): Result<Triple<PrayerSchedule, Double, Double>> = withContext(Dispatchers.IO) {
        try {
            val encodedCity = URLEncoder.encode(cityEn.trim(), "UTF-8")
            val encodedCountry = URLEncoder.encode(countryEn.trim(), "UTF-8")
            val url = "https://api.aladhan.com/v1/timingsByCity?city=$encodedCity&country=$encodedCountry&method=$methodId"

            val request = Request.Builder().url(url).build()
            val response = httpClient.newCall(request).execute()
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful || body.isBlank()) {
                return@withContext Result.failure(Exception("تعذر الاتصال بخدمة مواقيت الصلاة (${response.code})"))
            }

            val root = JSONObject(body)
            if (root.optInt("code", 0) != 200) {
                return@withContext Result.failure(Exception("المدينة غير معروفة في الخادم"))
            }

            val data = root.getJSONObject("data")
            val timings = data.getJSONObject("timings")
            val meta = data.optJSONObject("meta")

            val tzId = meta?.optString("timezone")?.takeIf { it.isNotBlank() } ?: fallbackTimeZoneId
            val lat = meta?.optDouble("latitude") ?: 21.4225
            val lng = meta?.optDouble("longitude") ?: 39.8262

            val fajr = cleanApiTime(timings.getString("Fajr"))
            val sunrise = cleanApiTime(timings.getString("Sunrise"))
            val dhuhr = cleanApiTime(timings.getString("Dhuhr"))
            val asr = cleanApiTime(timings.getString("Asr"))
            val maghrib = cleanApiTime(timings.getString("Maghrib"))
            val isha = cleanApiTime(timings.getString("Isha"))

            val schedule = buildScheduleFromTimes(
                fajr = fajr,
                sunrise = sunrise,
                dhuhr = dhuhr,
                asr = asr,
                maghrib = maghrib,
                isha = isha,
                cityName = cityAr,
                countryName = countryAr,
                timeZoneId = tzId,
                isOnlineVerified = true
            )
            Result.success(Triple(schedule, lat, lng))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun cleanApiTime(raw: String): String {
        // Strip suffixes like " (CEST)" or " (+01)"
        return raw.trim().substringBefore(" ").take(5)
    }

    fun buildScheduleFromTimes(
        fajr: String,
        sunrise: String,
        dhuhr: String,
        asr: String,
        maghrib: String,
        isha: String,
        cityName: String,
        countryName: String,
        timeZoneId: String,
        isOnlineVerified: Boolean,
        nowOverride: Calendar? = null
    ): PrayerSchedule {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val cal = nowOverride ?: Calendar.getInstance(tz)
        val nowHours = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0 + cal.get(Calendar.SECOND) / 3600.0

        val fajrH = parseTimeToHours(fajr)
        val sunriseH = parseTimeToHours(sunrise)
        val dhuhrH = parseTimeToHours(dhuhr)
        val asrH = parseTimeToHours(asr)
        val maghribH = parseTimeToHours(maghrib)
        val ishaH = parseTimeToHours(isha)

        val (nextPrayer, timeRemaining, nextTimeStr) = determineNextPrayer(
            now = nowHours,
            fajr = fajrH, fajrStr = fajr,
            sunrise = sunriseH, sunriseStr = sunrise,
            dhuhr = dhuhrH, dhuhrStr = dhuhr,
            asr = asrH, asrStr = asr,
            maghrib = maghribH, maghribStr = maghrib,
            isha = ishaH, ishaStr = isha
        )

        return PrayerSchedule(
            fajr = fajr,
            sunrise = sunrise,
            dhuhr = dhuhr,
            asr = asr,
            maghrib = maghrib,
            isha = isha,
            nextPrayer = nextPrayer,
            timeToNext = timeRemaining,
            nextPrayerTime = nextTimeStr,
            cityName = cityName,
            countryName = countryName,
            timeZoneId = timeZoneId,
            isOnlineVerified = isOnlineVerified
        )
    }

    private fun parseTimeToHours(hhmm: String): Double {
        val parts = hhmm.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h + m / 60.0
    }

    /**
     * Computes astronomical Prayer Schedule for given coordinates, city timezone, and method.
     */
    fun calculatePrayerTimes(
        latitude: Double,
        longitude: Double,
        calendar: Calendar? = null,
        cityName: String = "مكة المكرمة",
        countryName: String = "المملكة العربية السعودية",
        timeZoneId: String? = null,
        methodId: Int = 4
    ): PrayerSchedule {
        val resolvedTzId = timeZoneId?.takeIf { it.isNotBlank() }
            ?: popularCities.find { it.nameAr == cityName }?.timeZoneId
            ?: TimeZone.getDefault().id
        val tz = TimeZone.getTimeZone(resolvedTzId)
        val cal = calendar ?: Calendar.getInstance(tz)

        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)

        val timeZoneOffset = tz.getOffset(cal.timeInMillis) / 3600000.0

        // Julian date
        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)

        // Solar coordinates
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(Math.toRadians(g)) + 0.020 * sin(Math.toRadians(2 * g)))

        val e = 23.439 - 0.00000036 * d
        val ra = fixAngle(Math.toDegrees(atan2(cos(Math.toRadians(e)) * sin(Math.toRadians(l)), cos(Math.toRadians(l))))) / 15.0
        val dSun = Math.toDegrees(asin(sin(Math.toRadians(e)) * sin(Math.toRadians(l))))
        val eqT = q / 15.0 - ra

        // Transit (Dhuhr)
        val noon = fixHour(12.0 + timeZoneOffset - longitude / 15.0 - eqT)

        val country = countries.find { it.methodId == methodId }
        val fajrAngle = country?.fajrAngle ?: 18.0
        val ishaAngle = country?.ishaAngle ?: 17.0
        val ishaMinutes = country?.ishaIntervalMinutes

        val fajrT = sunDepressionTime(fajrAngle, dSun, latitude, noon, isMorning = true)
        val sunriseT = sunDepressionTime(0.833, dSun, latitude, noon, isMorning = true)
        val sunsetT = sunDepressionTime(0.833, dSun, latitude, noon, isMorning = false)
        val ishaT = if (ishaMinutes != null) {
            fixHour(sunsetT + ishaMinutes / 60.0)
        } else {
            sunDepressionTime(ishaAngle, dSun, latitude, noon, isMorning = false)
        }

        // Standard Shafi / Maliki / Hanbali Asr: shadow length factor = 1.0
        val asrT = asrTime(shadowFactor = 1.0, dSun = dSun, latitude = latitude, noon = noon)

        val fajrStr = formatTime(fajrT)
        val sunriseStr = formatTime(sunriseT)
        val dhuhrStr = formatTime(noon)
        val asrStr = formatTime(asrT)
        val maghribStr = formatTime(sunsetT)
        val ishaStr = formatTime(ishaT)

        val nowHours = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0 + cal.get(Calendar.SECOND) / 3600.0

        val (nextPrayer, timeRemaining, nextTimeStr) = determineNextPrayer(
            now = nowHours,
            fajr = fajrT, fajrStr = fajrStr,
            sunrise = sunriseT, sunriseStr = sunriseStr,
            dhuhr = noon, dhuhrStr = dhuhrStr,
            asr = asrT, asrStr = asrStr,
            maghrib = sunsetT, maghribStr = maghribStr,
            isha = ishaT, ishaStr = ishaStr
        )

        return PrayerSchedule(
            fajr = fajrStr,
            sunrise = sunriseStr,
            dhuhr = dhuhrStr,
            asr = asrStr,
            maghrib = maghribStr,
            isha = ishaStr,
            nextPrayer = nextPrayer,
            timeToNext = timeRemaining,
            nextPrayerTime = nextTimeStr,
            cityName = cityName,
            countryName = countryName,
            timeZoneId = resolvedTzId,
            isOnlineVerified = false
        )
    }

    private fun determineNextPrayer(
        now: Double,
        fajr: Double, fajrStr: String,
        sunrise: Double, sunriseStr: String,
        dhuhr: Double, dhuhrStr: String,
        asr: Double, asrStr: String,
        maghrib: Double, maghribStr: String,
        isha: Double, ishaStr: String
    ): Triple<PrayerName, String, String> {
        val prayers = listOf(
            Triple(PrayerName.FAJR, fajr, fajrStr),
            Triple(PrayerName.SUNRISE, sunrise, sunriseStr),
            Triple(PrayerName.DHUHR, dhuhr, dhuhrStr),
            Triple(PrayerName.ASR, asr, asrStr),
            Triple(PrayerName.MAGHRIB, maghrib, maghribStr),
            Triple(PrayerName.ISHA, isha, ishaStr)
        )

        for ((p, t, str) in prayers) {
            if (t > now) {
                val diffHours = t - now
                return Triple(p, formatDiff(diffHours), str)
            }
        }

        // After Isha, next is Fajr tomorrow
        val diffHours = (24.0 - now) + fajr
        return Triple(PrayerName.FAJR, formatDiff(diffHours), fajrStr)
    }

    private fun formatDiff(diffHours: Double): String {
        val totalMinutes = (diffHours * 60.0).roundToInt().coerceAtLeast(1)
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return when {
            h > 0 && m > 0 -> "باقي $h س و $m د"
            h > 0 -> "باقي $h ساعة"
            else -> "باقي $m دقيقة"
        }
    }

    /**
     * Sun depression below horizon (angle > 0 means below horizon, e.g. 18° for Fajr, 0.833° for Sunrise/Sunset).
     */
    private fun sunDepressionTime(angle: Double, dSun: Double, latitude: Double, noon: Double, isMorning: Boolean): Double {
        val latR = Math.toRadians(latitude)
        val dSunR = Math.toRadians(dSun)
        val angleR = Math.toRadians(angle)

        val cosH = (-sin(angleR) - sin(latR) * sin(dSunR)) / (cos(latR) * cos(dSunR))
        if (cosH < -1.0) return if (isMorning) 0.0 else 24.0
        if (cosH > 1.0) return if (isMorning) 24.0 else 0.0

        val h = Math.toDegrees(acos(cosH)) / 15.0
        return fixHour(if (isMorning) noon - h else noon + h)
    }

    /**
     * Corrected Asr prayer time: sun is ABOVE horizon by altitude = atan(1 / (shadowFactor + tan(|lat - decl|))).
     */
    private fun asrTime(shadowFactor: Double, dSun: Double, latitude: Double, noon: Double): Double {
        val latR = Math.toRadians(latitude)
        val dSunR = Math.toRadians(dSun)
        val asrAltitudeRad = atan(1.0 / (shadowFactor + tan(abs(latR - dSunR))))
        val cosH = (sin(asrAltitudeRad) - sin(latR) * sin(dSunR)) / (cos(latR) * cos(dSunR))
        if (cosH < -1.0 || cosH > 1.0) return fixHour(noon + 3.5)
        val h = Math.toDegrees(acos(cosH)) / 15.0
        return fixHour(noon + h)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun fixHour(h: Double): Double {
        var res = h
        while (res < 0) res += 24.0
        while (res >= 24.0) res -= 24.0
        return res
    }

    private fun fixAngle(a: Double): Double {
        var res = a
        while (res < 0) res += 360.0
        while (res >= 360.0) res -= 360.0
        return res
    }

    private fun formatTime(hoursFloat: Double): String {
        val fixed = fixHour(hoursFloat)
        val totalMinutes = (fixed * 60.0).roundToInt() % (24 * 60)
        val finalH = totalMinutes / 60
        val finalM = totalMinutes % 60
        return String.format(Locale.US, "%02d:%02d", finalH, finalM)
    }

    /**
     * Approximate Hijri date converter
     */
    fun getHijriCalendarDay(calendar: Calendar = Calendar.getInstance()): IslamicCalendarDay {
        val gregYear = calendar.get(Calendar.YEAR)
        val gregMonth = calendar.get(Calendar.MONTH) + 1
        val gregDay = calendar.get(Calendar.DAY_OF_MONTH)
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)

        val daysOfWeekAr = listOf(
            "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
        )
        val arabicDayOfWeek = daysOfWeekAr[(dayOfWeek - 1) % 7]

        val gregMonthsAr = listOf(
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
        )
        val arabicGregMonth = gregMonthsAr[(gregMonth - 1) % 12]

        val hijriMonthsAr = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
        )

        val jd = julianDate(gregYear, gregMonth, gregDay)
        val l = (jd - 1948440 + 10632).toLong()
        val n = ((l - 1) / 10631).toLong()
        val l1 = l - 10631 * n + 354
        val j = (((10985 - l1) / 5316).toLong() * ((50 * l1) / 17719).toLong()) + ((l1 / 5670).toLong() * ((43 * l1) / 15238).toLong())
        val l2 = l1 - (((30 - j) / 15).toLong() * ((17719 * j) / 50).toLong()) - ((j / 16).toLong() * ((15238 * j) / 43).toLong()) + 29
        val m = ((24 * l2) / 709).toInt()
        val d = (l2 - (709 * m) / 24).toInt()
        val y = (30 * n + j - 30).toInt()

        val hijriMonthIndex = ((m - 1) % 12).coerceIn(0, 11)
        val hijriMonthName = hijriMonthsAr[hijriMonthIndex]

        val event = when {
            m == 9 -> "شهر رمضان المبارك"
            m == 10 && d == 1 -> "عيد الفطر المبارك"
            m == 12 && d == 9 -> "يوم عرفة"
            m == 12 && d == 10 -> "عيد الأضحى المبارك"
            m == 1 && d == 1 -> "رأس السنة الهجرية"
            m == 1 && d == 10 -> "يوم عاشوراء"
            m == 3 && d == 12 -> "المولد النبوي الشريف"
            m == 7 && d == 27 -> "الإسراء والمعراج"
            m == 8 && d == 15 -> "ليلة النصف من شعبان"
            else -> null
        }

        return IslamicCalendarDay(
            hijriDay = d.coerceIn(1, 30),
            hijriMonthNameAr = hijriMonthName,
            hijriYear = y,
            gregorianDay = gregDay,
            gregorianMonthNameAr = arabicGregMonth,
            gregorianYear = gregYear,
            dayOfWeekAr = arabicDayOfWeek,
            islamicEvent = event
        )
    }
}
