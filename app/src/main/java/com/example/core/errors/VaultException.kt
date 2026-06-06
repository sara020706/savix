package com.example.core.errors

enum class VaultExceptionType {
    WRONG_PASSWORD,
    DECRYPTION_FAILED,
    ENCRYPTION_FAILED,
    KEY_DERIVATION_FAILED,
    FILE_NOT_FOUND,
    FILE_WRITE_FAILED,
    FILE_CORRUPTED,
    STORAGE_ERROR,
    BIOMETRIC_FAILED,
    BIOMETRIC_NOT_AVAILABLE,
    ATOMIC_WRITE_FAILED,
    OPERATION_NOT_ALLOWED,
    NOT_FOUND,
    UNAUTHORIZED,
    UNKNOWN
}

class VaultException(
    val type: VaultExceptionType,
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)
