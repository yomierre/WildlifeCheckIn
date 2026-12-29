package com.example.wildlifecheckin

data class Sighting(
    val id: String,
    val researcherName: String,
    val passportMasked: String,
    val observationType: String,
    val speciesOrHabitat: String,
    val latitude: Double,
    val longitude: Double,
    val checkedInAt: String
)