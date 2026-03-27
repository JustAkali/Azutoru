package com.umiguide.data.model

data class Place(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val description: String = ""
)
