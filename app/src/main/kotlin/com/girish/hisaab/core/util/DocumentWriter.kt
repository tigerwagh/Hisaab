package com.girish.hisaab.core.util

import android.content.Context
import androidx.core.net.toUri
import com.girish.hisaab.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/** Writes text to a file I picked in Android's own file picker. */
class DocumentWriter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val io: CoroutineDispatcher,
) {
    /** False when the file can't be written, e.g. because the storage is full. */
    suspend fun write(uri: String, text: String): Boolean = withContext(io) {
        try {
            context.contentResolver.openOutputStream(uri.toUri(), "wt")?.use { it.write(text.toByteArray()) } != null
        } catch (@Suppress("SwallowedException") e: IOException) {
            false
        }
    }
}
