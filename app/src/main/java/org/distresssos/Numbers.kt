package org.distresssos

data class Emergency(val police: String, val ambulance: String, val fire: String)

/** Verify your country's entry before release. */
object Numbers {
    private fun one(n: String) = Emergency(n, n, n)
    private val table = mapOf(
        "NP" to Emergency("100", "102", "101"),
        "IN" to one("112"), "US" to one("911"), "CA" to one("911"), "GB" to one("999"),
        "AU" to one("000"), "NZ" to one("111"), "BD" to one("999"),
        "CN" to Emergency("110", "120", "119"), "JP" to Emergency("110", "119", "119"),
        "KR" to Emergency("112", "119", "119"), "PK" to Emergency("15", "1122", "16"),
        "DE" to Emergency("110", "112", "112"), "FR" to one("112"), "ES" to one("112"),
        "IT" to one("112"), "NL" to one("112"), "SE" to one("112"),
    )
    fun forCountry(code: String?): Emergency? = table[code?.uppercase()]
}
