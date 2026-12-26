package com.danish.opendial.data

/** Offline list of countries used by the Dial Pad country selector. No network lookup. */
data class DialCountry(
    val iso: String,
    val name: String,
    val flag: String,
    val dialCode: String
)

object DialCountries {
    val all: List<DialCountry> = listOf(
        DialCountry("US", "United States", "\uD83C\uDDFA\uD83C\uDDF8", "+1"),
        DialCountry("IN", "India", "\uD83C\uDDEE\uD83C\uDDF3", "+91"),
        DialCountry("GB", "United Kingdom", "\uD83C\uDDEC\uD83C\uDDE7", "+44"),
        DialCountry("CA", "Canada", "\uD83C\uDDE8\uD83C\uDDE6", "+1"),
        DialCountry("AU", "Australia", "\uD83C\uDDE6\uD83C\uDDFA", "+61"),
        DialCountry("AE", "United Arab Emirates", "\uD83C\uDDE6\uD83C\uDDEA", "+971"),
        DialCountry("SA", "Saudi Arabia", "\uD83C\uDDF8\uD83C\uDDE6", "+966"),
        DialCountry("PK", "Pakistan", "\uD83C\uDDF5\uD83C\uDDF0", "+92"),
        DialCountry("BD", "Bangladesh", "\uD83C\uDDE7\uD83C\uDDE9", "+880"),
        DialCountry("NP", "Nepal", "\uD83C\uDDF3\uD83C\uDDF5", "+977"),
        DialCountry("LK", "Sri Lanka", "\uD83C\uDDF1\uD83C\uDDF0", "+94"),
        DialCountry("DE", "Germany", "\uD83C\uDDE9\uD83C\uDDEA", "+49"),
        DialCountry("FR", "France", "\uD83C\uDDEB\uD83C\uDDF7", "+33"),
        DialCountry("IT", "Italy", "\uD83C\uDDEE\uD83C\uDDF9", "+39"),
        DialCountry("ES", "Spain", "\uD83C\uDDEA\uD83C\uDDF8", "+34"),
        DialCountry("NL", "Netherlands", "\uD83C\uDDF3\uD83C\uDDF1", "+31"),
        DialCountry("SE", "Sweden", "\uD83C\uDDF8\uD83C\uDDEA", "+46"),
        DialCountry("CH", "Switzerland", "\uD83C\uDDE8\uD83C\uDDED", "+41"),
        DialCountry("PL", "Poland", "\uD83C\uDDF5\uD83C\uDDF1", "+48"),
        DialCountry("PT", "Portugal", "\uD83C\uDDF5\uD83C\uDDF9", "+351"),
        DialCountry("TR", "Turkey", "\uD83C\uDDF9\uD83C\uDDF7", "+90"),
        DialCountry("RU", "Russia", "\uD83C\uDDF7\uD83C\uDDFA", "+7"),
        DialCountry("BR", "Brazil", "\uD83C\uDDE7\uD83C\uDDF7", "+55"),
        DialCountry("MX", "Mexico", "\uD83C\uDDF2\uD83C\uDDFD", "+52"),
        DialCountry("AR", "Argentina", "\uD83C\uDDE6\uD83C\uDDF7", "+54"),
        DialCountry("CL", "Chile", "\uD83C\uDDE8\uD83C\uDDF1", "+56"),
        DialCountry("CO", "Colombia", "\uD83C\uDDE8\uD83C\uDDF4", "+57"),
        DialCountry("ZA", "South Africa", "\uD83C\uDDFF\uD83C\uDDE6", "+27"),
        DialCountry("NG", "Nigeria", "\uD83C\uDDF3\uD83C\uDDEC", "+234"),
        DialCountry("KE", "Kenya", "\uD83C\uDDF0\uD83C\uDDEA", "+254"),
        DialCountry("EG", "Egypt", "\uD83C\uDDEA\uD83C\uDDEC", "+20"),
        DialCountry("CN", "China", "\uD83C\uDDE8\uD83C\uDDF3", "+86"),
        DialCountry("JP", "Japan", "\uD83C\uDDEF\uD83C\uDDF5", "+81"),
        DialCountry("KR", "South Korea", "\uD83C\uDDF0\uD83C\uDDF7", "+82"),
        DialCountry("SG", "Singapore", "\uD83C\uDDF8\uD83C\uDDEC", "+65"),
        DialCountry("MY", "Malaysia", "\uD83C\uDDF2\uD83C\uDDFE", "+60"),
        DialCountry("ID", "Indonesia", "\uD83C\uDDEE\uD83C\uDDE9", "+62"),
        DialCountry("PH", "Philippines", "\uD83C\uDDF5\uD83C\uDDED", "+63"),
        DialCountry("TH", "Thailand", "\uD83C\uDDF9\uD83C\uDDED", "+66"),
        DialCountry("VN", "Vietnam", "\uD83C\uDDFB\uD83C\uDDF3", "+84")
    )

    fun byIso(iso: String?): DialCountry =
        all.firstOrNull { it.iso.equals(iso, ignoreCase = true) } ?: all.first()
}
