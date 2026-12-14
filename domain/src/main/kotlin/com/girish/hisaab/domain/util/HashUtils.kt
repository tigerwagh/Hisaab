package com.girish.hisaab.domain.util

import java.security.MessageDigest
import java.time.Instant

/** "abc" → "ba7816bf…" (64 lowercase hex characters) */
fun sha256(text: String): String =
    MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

/** The same SMS always gives the same hash, however it reached the app (SPEC FR-D1). */
fun smsIdentityHash(senderCore: String, body: String, smscAt: Instant): String =
    sha256("$senderCore\u0000$body\u0000${smscAt.toEpochMilli()}")
