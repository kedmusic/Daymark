package com.daymark.app.model

enum class CircleCategory(val displayName: String) {
    FAMILY("Family"),
    FRIENDS("Friends"),
    OFFICE("Office"),
    OTHER("Other")
}

data class Circle(
    val id: String,
    val name: String,
    val category: CircleCategory,
    val description: String = ""
)
