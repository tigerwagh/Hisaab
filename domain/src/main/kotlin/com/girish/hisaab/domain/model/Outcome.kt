package com.girish.hisaab.domain.model

import kotlin.coroutines.cancellation.CancellationException

/** The result of a use case. Exceptions never travel further than this (CODING-STANDARDS §8). */
sealed interface Outcome<out T> {
    data class Ok<T>(val value: T) : Outcome<T>

    data class Err(val error: DomainError) : Outcome<Nothing>
}

enum class DomainError { EMPTY_NOTE, MISSING_CATEGORY, INVALID_AMOUNT, NOT_FOUND, NOT_ALLOWED, NO_PERMISSION, STORAGE }

/** Thrown inside [outcomeOf] blocks to stop early with a known error. */
class DomainException(val error: DomainError) : Exception(error.name)

fun fail(error: DomainError): Nothing = throw DomainException(error)

/** Runs [block] and turns any failure into an [Outcome.Err]. Cancellation still propagates. */
@Suppress("TooGenericExceptionCaught") // This is the one boundary where every failure is converted.
inline fun <T> outcomeOf(block: () -> T): Outcome<T> = try {
    Outcome.Ok(block())
} catch (e: CancellationException) {
    throw e
} catch (e: DomainException) {
    Outcome.Err(e.error)
} catch (@Suppress("SwallowedException") e: Exception) {
    Outcome.Err(DomainError.STORAGE)
}
