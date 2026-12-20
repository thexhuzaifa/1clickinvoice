package com.invoice.oneclick.domain.model

data class Item(
    val id: Long = 0,
    val name: String = "",
    val defaultPrice: Double = 0.0,
    val unit: String = "Per project"
)
