package com.pawrescue.app.utils

object Validation {
    fun name(value: String) = value.trim().length in 2..80

    fun phone(value: String) = Regex("\\+?[0-9]{8,15}").matches(value.trim())

    fun description(value: String) = value.trim().length in 5..1200

    fun point(lat: Double, lng: Double) = lat in -90.0..90.0 && lng in -180.0..180.0
}
