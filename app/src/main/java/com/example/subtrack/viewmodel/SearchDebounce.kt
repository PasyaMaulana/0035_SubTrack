package com.example.subtrack.viewmodel

private const val SEARCH_DEBOUNCE_MS = 400L

// Jeda sebelum request pencarian dikirim, supaya tidak ada request di setiap ketikan.
// Kata kunci kosong (pencarian dihapus) langsung dimuat tanpa jeda.
fun searchDebounceMs(keyword: String): Long = if (keyword.isBlank()) 0L else SEARCH_DEBOUNCE_MS
