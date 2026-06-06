package com.example.core.errors

enum class VaultExceptionType {
    DECRYPTION_FAILED,
    ENCRYPTION_FAILED,
    KEY_DERIVATION_FAILED,
    FILE_NOT_FOUND,
    FILE_WRITE_FAILED,
    UNAUTHORIZED,
    INVALID_PASSWORD,
    UNKNOWN
}

class VaultException(
    val type: VaultExceptionType,
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)
