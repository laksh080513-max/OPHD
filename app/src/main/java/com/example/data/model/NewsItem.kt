package com.example.data.model

data class NewsItem(
    val title: String,
    val source: String,
    val symbol: String,
    val time: String,
    val timestampMs: Long = 0L,
    val link: String = ""
)
