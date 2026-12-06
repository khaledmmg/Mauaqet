package com.example.domain.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class OfflineCity(
  val name: String,
  val country: String,
  val latitude: Double,
  val longitude: Double,
  val timezoneId: String,
) {
  val displayLabel: String
    get() = "$name, $country"
}

/**
 * Bundled offline world gazetteer enabling instant city selection, IANA timezone resolution,
 * and reverse-geocoding fallback when the device has no internet connection.
 */
object OfflineCityGazetteer {

  val cities: List<OfflineCity> =
    listOf(
      // Middle East & North Africa
      OfflineCity("Makkah", "Saudi Arabia", 21.4225, 39.8262, "Asia/Riyadh"),
      OfflineCity("Madinah", "Saudi Arabia", 24.4672, 39.6111, "Asia/Riyadh"),
      OfflineCity("Riyadh", "Saudi Arabia", 24.7136, 46.6753, "Asia/Riyadh"),
      OfflineCity("Jeddah", "Saudi Arabia", 21.4858, 39.1925, "Asia/Riyadh"),
      OfflineCity("Dammam", "Saudi Arabia", 26.4207, 50.0888, "Asia/Riyadh"),
      OfflineCity("Cairo", "Egypt", 30.0444, 31.2357, "Africa/Cairo"),
      OfflineCity("Alexandria", "Egypt", 31.2001, 29.9187, "Africa/Cairo"),
      OfflineCity("Luxor", "Egypt", 25.6872, 32.6396, "Africa/Cairo"),
      OfflineCity("Aswan", "Egypt", 24.0889, 32.8998, "Africa/Cairo"),
      OfflineCity("Dubai", "UAE", 25.2048, 55.2708, "Asia/Dubai"),
      OfflineCity("Abu Dhabi", "UAE", 24.4539, 54.3773, "Asia/Dubai"),
      OfflineCity("Doha", "Qatar", 25.2854, 51.5310, "Asia/Qatar"),
      OfflineCity("Kuwait City", "Kuwait", 29.3759, 47.9774, "Asia/Kuwait"),
      OfflineCity("Manama", "Bahrain", 26.2285, 50.5860, "Asia/Bahrain"),
      OfflineCity("Muscat", "Oman", 23.5880, 58.3829, "Asia/Muscat"),
      OfflineCity("Amman", "Jordan", 31.9454, 35.9284, "Asia/Amman"),
      OfflineCity("Jerusalem", "Palestine", 31.7683, 35.2137, "Asia/Jerusalem"),
      OfflineCity("Beirut", "Lebanon", 33.8938, 35.5018, "Asia/Beirut"),
      OfflineCity("Damascus", "Syria", 33.5138, 36.2765, "Asia/Damascus"),
      OfflineCity("Baghdad", "Iraq", 33.3152, 44.3661, "Asia/Baghdad"),
      OfflineCity("Sana'a", "Yemen", 15.3694, 44.1910, "Asia/Aden"),
      OfflineCity("Tehran", "Iran", 35.6892, 51.3890, "Asia/Tehran"),
      OfflineCity("Casablanca", "Morocco", 33.5731, -7.5898, "Africa/Casablanca"),
      OfflineCity("Rabat", "Morocco", 34.0209, -6.8416, "Africa/Casablanca"),
      OfflineCity("Marrakesh", "Morocco", 31.6295, -7.9811, "Africa/Casablanca"),
      OfflineCity("Algiers", "Algeria", 36.7538, 3.0588, "Africa/Algiers"),
      OfflineCity("Tunis", "Tunisia", 36.8065, 10.1815, "Africa/Tunis"),
      OfflineCity("Tripoli", "Libya", 32.8872, 13.1913, "Africa/Tripoli"),
      OfflineCity("Khartoum", "Sudan", 15.5007, 32.5599, "Africa/Khartoum"),

      // Sub-Saharan Africa
      OfflineCity("Lagos", "Nigeria", 6.5244, 3.3792, "Africa/Lagos"),
      OfflineCity("Abuja", "Nigeria", 9.0765, 7.3986, "Africa/Lagos"),
      OfflineCity("Kano", "Nigeria", 12.0022, 8.5920, "Africa/Lagos"),
      OfflineCity("Dakar", "Senegal", 14.7167, -17.4677, "Africa/Dakar"),
      OfflineCity("Accra", "Ghana", 5.6037, -0.1870, "Africa/Accra"),
      OfflineCity("Nairobi", "Kenya", -1.2921, 36.8219, "Africa/Nairobi"),
      OfflineCity("Mombasa", "Kenya", -4.0435, 39.6682, "Africa/Nairobi"),
      OfflineCity("Addis Ababa", "Ethiopia", 9.0054, 38.7636, "Africa/Addis_Ababa"),
      OfflineCity("Mogadishu", "Somalia", 2.0469, 45.3182, "Africa/Mogadishu"),
      OfflineCity("Dar es Salaam", "Tanzania", -6.7924, 39.2083, "Africa/Dar_es_Salaam"),
      OfflineCity("Johannesburg", "South Africa", -26.2041, 28.0473, "Africa/Johannesburg"),
      OfflineCity("Cape Town", "South Africa", -33.9249, 18.4241, "Africa/Johannesburg"),

      // Europe & Turkey
      OfflineCity("Istanbul", "Turkey", 41.0082, 28.9784, "Europe/Istanbul"),
      OfflineCity("Ankara", "Turkey", 39.9334, 32.8597, "Europe/Istanbul"),
      OfflineCity("Izmir", "Turkey", 38.4237, 27.1428, "Europe/Istanbul"),
      OfflineCity("London", "United Kingdom", 51.5074, -0.1278, "Europe/London"),
      OfflineCity("Birmingham", "United Kingdom", 52.4862, -1.8904, "Europe/London"),
      OfflineCity("Manchester", "United Kingdom", 53.4808, -2.2426, "Europe/London"),
      OfflineCity("Edinburgh", "United Kingdom", 55.9533, -3.1883, "Europe/London"),
      OfflineCity("Paris", "France", 48.8566, 2.3522, "Europe/Paris"),
      OfflineCity("Marseille", "France", 43.2965, 5.3698, "Europe/Paris"),
      OfflineCity("Lyon", "France", 45.7640, 4.8357, "Europe/Paris"),
      OfflineCity("Berlin", "Germany", 52.5200, 13.4050, "Europe/Berlin"),
      OfflineCity("Munich", "Germany", 48.1351, 11.5820, "Europe/Berlin"),
      OfflineCity("Frankfurt", "Germany", 50.1109, 8.6821, "Europe/Berlin"),
      OfflineCity("Amsterdam", "Netherlands", 52.3676, 4.9041, "Europe/Amsterdam"),
      OfflineCity("Brussels", "Belgium", 50.8503, 4.3517, "Europe/Brussels"),
      OfflineCity("Madrid", "Spain", 40.4168, -3.7038, "Europe/Madrid"),
      OfflineCity("Barcelona", "Spain", 41.3874, 2.1686, "Europe/Madrid"),
      OfflineCity("Rome", "Italy", 41.9028, 12.4964, "Europe/Rome"),
      OfflineCity("Milan", "Italy", 45.4642, 9.1900, "Europe/Rome"),
      OfflineCity("Vienna", "Austria", 48.2082, 16.3738, "Europe/Vienna"),
      OfflineCity("Zurich", "Switzerland", 47.3769, 8.5417, "Europe/Zurich"),
      OfflineCity("Sarajevo", "Bosnia & Herzegovina", 43.8563, 18.4131, "Europe/Sarajevo"),
      OfflineCity("Stockholm", "Sweden", 59.3293, 18.0686, "Europe/Stockholm"),
      OfflineCity("Oslo", "Norway", 59.9139, 10.7522, "Europe/Oslo"),
      OfflineCity("Copenhagen", "Denmark", 55.6761, 12.5683, "Europe/Copenhagen"),
      OfflineCity("Helsinki", "Finland", 60.1699, 24.9384, "Europe/Helsinki"),
      OfflineCity("Moscow", "Russia", 55.7558, 37.6173, "Europe/Moscow"),
      OfflineCity("Kazan", "Russia", 55.7887, 49.1221, "Europe/Moscow"),
      OfflineCity("Reykjavik", "Iceland", 64.1466, -21.9426, "Atlantic/Reykjavik"),

      // South & Central Asia
      OfflineCity("Karachi", "Pakistan", 24.8607, 67.0011, "Asia/Karachi"),
      OfflineCity("Lahore", "Pakistan", 31.5204, 74.3587, "Asia/Karachi"),
      OfflineCity("Islamabad", "Pakistan", 33.6844, 73.0479, "Asia/Karachi"),
      OfflineCity("New Delhi", "India", 28.6139, 77.2090, "Asia/Kolkata"),
      OfflineCity("Mumbai", "India", 19.0760, 72.8777, "Asia/Kolkata"),
      OfflineCity("Hyderabad", "India", 17.3850, 78.4867, "Asia/Kolkata"),
      OfflineCity("Bengaluru", "India", 12.9716, 77.5946, "Asia/Kolkata"),
      OfflineCity("Dhaka", "Bangladesh", 23.8103, 90.4125, "Asia/Dhaka"),
      OfflineCity("Chittagong", "Bangladesh", 22.3569, 91.7832, "Asia/Dhaka"),
      OfflineCity("Colombo", "Sri Lanka", 6.9271, 79.8612, "Asia/Colombo"),
      OfflineCity("Kabul", "Afghanistan", 34.5553, 69.2075, "Asia/Kabul"),
      OfflineCity("Tashkent", "Uzbekistan", 41.2995, 69.2401, "Asia/Tashkent"),
      OfflineCity("Almaty", "Kazakhstan", 43.2220, 76.8512, "Asia/Almaty"),
      OfflineCity("Baku", "Azerbaijan", 40.4093, 49.8671, "Asia/Baku"),

      // Southeast & East Asia
      OfflineCity("Kuala Lumpur", "Malaysia", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
      OfflineCity("Singapore", "Singapore", 1.3521, 103.8198, "Asia/Singapore"),
      OfflineCity("Jakarta", "Indonesia", -6.2088, 106.8456, "Asia/Jakarta"),
      OfflineCity("Surabaya", "Indonesia", -7.2575, 112.7521, "Asia/Jakarta"),
      OfflineCity("Bandung", "Indonesia", -6.9175, 107.6191, "Asia/Jakarta"),
      OfflineCity("Bandar Seri Begawan", "Brunei", 4.9031, 114.9398, "Asia/Brunei"),
      OfflineCity("Bangkok", "Thailand", 13.7563, 100.5018, "Asia/Bangkok"),
      OfflineCity("Manila", "Philippines", 14.5995, 120.9842, "Asia/Manila"),
      OfflineCity("Tokyo", "Japan", 35.6762, 139.6503, "Asia/Tokyo"),
      OfflineCity("Osaka", "Japan", 34.6937, 135.5023, "Asia/Tokyo"),
      OfflineCity("Seoul", "South Korea", 37.5665, 126.9780, "Asia/Seoul"),
      OfflineCity("Beijing", "China", 39.9042, 116.4074, "Asia/Shanghai"),
      OfflineCity("Hong Kong", "China", 22.3193, 114.1694, "Asia/Hong_Kong"),

      // Americas
      OfflineCity("New York", "USA", 40.7128, -74.0060, "America/New_York"),
      OfflineCity("Washington, D.C.", "USA", 38.9072, -77.0369, "America/New_York"),
      OfflineCity("Dearborn", "USA", 42.3223, -83.1763, "America/Detroit"),
      OfflineCity("Chicago", "USA", 41.8781, -87.6298, "America/Chicago"),
      OfflineCity("Houston", "USA", 29.7604, -95.3698, "America/Chicago"),
      OfflineCity("Dallas", "USA", 32.7767, -96.7970, "America/Chicago"),
      OfflineCity("Los Angeles", "USA", 34.0522, -118.2437, "America/Los_Angeles"),
      OfflineCity("San Francisco", "USA", 37.7749, -122.4194, "America/Los_Angeles"),
      OfflineCity("Seattle", "USA", 47.6062, -122.3321, "America/Los_Angeles"),
      OfflineCity("Toronto", "Canada", 43.6532, -79.3832, "America/Toronto"),
      OfflineCity("Montreal", "Canada", 45.5017, -73.5673, "America/Toronto"),
      OfflineCity("Vancouver", "Canada", 49.2827, -123.1207, "America/Vancouver"),
      OfflineCity("Mexico City", "Mexico", 19.4326, -99.1332, "America/Mexico_City"),
      OfflineCity("São Paulo", "Brazil", -23.5505, -46.6333, "America/Sao_Paulo"),
      OfflineCity("Buenos Aires", "Argentina", -34.6037, -58.3816, "America/Argentina/Buenos_Aires"),

      // Oceania
      OfflineCity("Sydney", "Australia", -33.8688, 151.2093, "Australia/Sydney"),
      OfflineCity("Melbourne", "Australia", -37.8136, 144.9631, "Australia/Melbourne"),
      OfflineCity("Perth", "Australia", -31.9505, 115.8605, "Australia/Perth"),
      OfflineCity("Auckland", "New Zealand", -36.8485, 174.7633, "Pacific/Auckland"),
    )

  fun search(query: String): List<OfflineCity> {
    val trimmed = query.trim().lowercase()
    if (trimmed.isEmpty()) return cities.take(12)
    return cities
      .filter {
        it.name.lowercase().contains(trimmed) || it.country.lowercase().contains(trimmed)
      }
      .take(20)
  }

  /**
   * Resolves a human-readable label offline when Android Geocoder has no internet connectivity.
   * Returns exact city if within 40 km, "Near <City>" if within 160 km, or null otherwise.
   */
  fun findNearestCityLabel(
    latitude: Double,
    longitude: Double,
    maxDistanceKm: Double = 160.0,
  ): String? {
    var bestCity: OfflineCity? = null
    var bestDist = Double.MAX_VALUE
    for (city in cities) {
      val d = haversineKm(latitude, longitude, city.latitude, city.longitude)
      if (d < bestDist) {
        bestDist = d
        bestCity = city
      }
    }
    val match = bestCity ?: return null
    return when {
      bestDist <= 40.0 -> match.displayLabel
      bestDist <= maxDistanceKm -> "Near ${match.displayLabel}"
      else -> null
    }
  }

  private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a =
      sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
  }
}
