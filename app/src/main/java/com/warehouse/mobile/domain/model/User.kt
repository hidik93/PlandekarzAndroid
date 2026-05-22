package com.warehouse.mobile.domain.model

data class User(
    val id: Long,
    val username: String,
    val fullName: String,
    val email: String?,
    val roles: List<String>,
    val lastLogin: String?
)
