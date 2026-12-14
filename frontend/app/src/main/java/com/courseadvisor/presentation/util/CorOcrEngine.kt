package com.courseadvisor.presentation.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.courseadvisor.core.model.Course
import com.courseadvisor.data.model.CorScanResult
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.InputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max

object CorOcrEngine {

    val SAMPLE_MSU_NAAWAN_COR_TEXT = """
        MINDANAO STATE UNIVERSITY AT NAAWAN
        9023 Naawan, Misamis Oriental
        CERTIFICATE OF REGISTRATION
        
        NAME OF STUDENT : SIALANA, CRISTY MAE ALCOVER       ID NUMBER : 1021127
        COURSE          : Bachelor of Science in Fisheries, 2023 ACAD. YEAR : 2026-2027
        SCHOLARSHIP     :                                   SEMESTER  : 1st semester
        
        SUBJECT  SECTION  UNITS  DESCRIPTION                     SCHEDULE             ROOM
        FIS130   FIS3 - C   3    Aquaculture 2                   TH 07:00am-09:30am   TBA
        FIS134   FIS3 - C   3    Fish Genetics and Breeding      TH 09:30am-12:00pm   TBA
        FIS150   FIS3-C     3    Fisheries Statistics            TH 01:00pm-02:30pm   TBA
        
        Total Subjects : 3        Total Units : 9.0
        Date Printed : 08/17/26 12:04pm
        Printed By : SABILLA, Jeciela
        STUDENT'S COPY   SC31019060
        ARLEEN B. UY
        REGISTRAR
    """.trimIndent()

    /**
     * Processes an image or PDF URI, performs on-device ML Kit OCR, and returns the extracted COR result and preview bitmap.
     */
    suspend fun processUri(
        context: Context,
        uri: Uri,
        curriculumCourses: List<Course>
    ): Pair<CorScanResult, Bitmap?> = withContext(Dispatchers.IO) {
        val mimeType = context.contentResolver.getType(uri) ?: ""
        val bitmap = if (mimeType.contains("pdf", ignoreCase = true) || uri.toString().endsWith(".pdf", ignoreCase = true)) {
            renderPdfFirstPage(context, uri)
        } else {
            decodeAndOrientBitmap(context, uri)
        }

        if (bitmap == null) {
            return@withContext Pair(
                CorScanResult(
                    isSuccess = false,
                    errorMessage = "Failed to load document. Please check the file format (JPG, PNG, or PDF)."
                ),
                null
            )
        }

        val scanResult = processBitmap(bitmap, curriculumCourses)
        Pair(scanResult, bitmap)
    }

    /**
     * Performs on-device ML Kit text recognition on a Bitmap.
     */
    suspend fun processBitmap(
        bitmap: Bitmap,
        curriculumCourses: List<Course>
    ): CorScanResult = withContext(Dispatchers.Default) {
        try {
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)

            val visionText = suspendCancellableCoroutine { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { result ->
                        cont.resume(result)
                    }
                    .addOnFailureListener { exception ->
                        cont.resumeWithException(exception)
                    }
            }

            CorOcrParser.parse(visionText.text, curriculumCourses)
        } catch (e: Exception) {
            CorScanResult(
                isSuccess = false,
                errorMessage = "Text recognition failed: ${e.localizedMessage ?: "Unknown error"}. You can enter subjects manually or try a clearer image."
            )
        }
    }

    /**
     * Loads the reference sample COR for demonstration or quick testing.
     */
    fun loadSampleCor(curriculumCourses: List<Course>): CorScanResult {
        return CorOcrParser.parse(SAMPLE_MSU_NAAWAN_COR_TEXT, curriculumCourses)
    }

    private fun decodeAndOrientBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }

            // Downsample to max 2048px to keep memory safe while preserving sharp text
            val maxDimension = max(options.outWidth, options.outHeight)
            var sampleSize = 1
            while (maxDimension / sampleSize > 2048) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decodedBitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOptions)
            } ?: return null

            // Correct EXIF orientation
            val orientation = getExifOrientation(context, uri)
            rotateBitmap(decodedBitmap, orientation)
        } catch (e: Exception) {
            null
        }
    }

    private fun getExifOrientation(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream: InputStream ->
                val exif = ExifInterface(stream)
                exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
    }

    private fun rotateBitmap(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return try {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated != bitmap) bitmap.recycle()
            rotated
        } catch (e: Exception) {
            bitmap
        }
    }

    private fun renderPdfFirstPage(context: Context, uri: Uri): Bitmap? {
        return try {
            val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
            val renderer = PdfRenderer(pfd)
            if (renderer.pageCount == 0) {
                renderer.close()
                pfd.close()
                return null
            }
            val page = renderer.openPage(0)
            // Render at 2x resolution for OCR clarity
            val width = page.width * 2
            val height = page.height * 2
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            renderer.close()
            pfd.close()
            bitmap
        } catch (e: Exception) {
            null
        }
    }
}
