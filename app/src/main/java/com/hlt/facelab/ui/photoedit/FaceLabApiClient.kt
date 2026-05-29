package com.hlt.facelab.ui.photoedit

import android.util.Log
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

// 1. Production Network Request / Response Models (Mapped to exact snake_case JSON fields)
data class SignedUrlRequest(
    val file_key: String,
    val app_id: String = "com.lyrebirdstudio.facelab",
    val app_platform: String = "ANDROID",
    val operation_type: String = "facelab"
)

data class SignedUrlResponse(
    val data: SignedUrlData
) {
    data class SignedUrlData(
        val correlation_id: String,
        val upload_url: String
    )
}

data class StateFetchingResponse(
    val data: StateFetchingData?
) {
    data class StateFetchingData(
        val process: ProcessState,
        val signed_urls: List<String>?,
        val context: ProcessContext
    )

    data class ProcessState(
        val correlation_id: String,
        val user_id: String = "undefined",
        val operation_type: String = "facelab",
        val state: String,             // "SUCCESS"
        val sub_state: String,         // "FILTERS_READY" or "READY_TO_APPLY_FACE_FILTER" or "COMPLETED"
        val sub_state_category: String, // "READY"
        val producer: String,
        val app_id: String = "com.lyrebirdstudio.facelab",
        val app_platform: String = "ANDROID",
        val delete_time: Double
    )

    data class ProcessContext(
        val filters_url: String,
        val image_id: String,
        val face_details: List<FaceDetail>,
        val s3_object_key: String,
        val face_service: String
    )

    data class FaceDetail(
        val face_id: String,
        val age: Int = -1,
        val gender: String,
        val bounding_box: BoundingBox
    )

    data class BoundingBox(
        val height: Double,
        val left: Double,
        val top: Double,
        val width: Double
    )
}

data class ApplyFilterRequest(
    val app_id: String = "com.lyrebirdstudio.facelab",
    val app_platform: String = "ANDROID",
    val correlation_id: String,
    val face_id: String,
    val filter_id: String,
    val image_id: String,
    val invoice_token: String? = null,
    val operation_type: String = "facelab"
)

data class ApplyFilterResponse(
    val data: ApplyFilterData
) {
    data class ApplyFilterData(
        val statusCode: Int = 200,
        val message: String? = null,
        val correlation_id: String? = null,
        val sub_state: String? = null
    )
}

// 2. FaceLab AI API Client - Performing REAL HTTP requests to Appstr servers
object FaceLabApiClient {
    private const val TAG = "FaceLabApiClient"
    private const val BASE_URL = "https://cloud-api.appstr.org/image-process"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    /**
     * Step 1 & 2: Fetches S3 Upload Presigned URL and uploads the photo binary file to AWS S3.
     * Returns the imageId, faceId, and correlationId in a Triple.
     */
    suspend fun uploadPhotoAndFetchState(file: File): Triple<String, String, String> = withContext(Dispatchers.IO) {
        val fileKey = "${System.currentTimeMillis()}.jpg"
        val requestBody = SignedUrlRequest(file_key = fileKey)
        val jsonRequest = gson.toJson(requestBody)

        Log.d(TAG, "--> POST $BASE_URL/signed-url")
        Log.d(TAG, "Headers: [Content-Type: application/json; charset=utf-8, User-Agent: okhttp/4.12.0]")
        Log.d(TAG, "Body: $jsonRequest")

        // API 1: Fetch S3 Presigned URL from Appstr Server
        val signedUrlRequest = Request.Builder()
            .url("$BASE_URL/signed-url")
            .post(jsonRequest.toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull()))
            .header("User-Agent", "okhttp/4.12.0")
            .build()

        client.newCall(signedUrlRequest).execute().use { response ->
            Log.d(TAG, "<-- ${response.code} ${response.message} $BASE_URL/signed-url")
            val responseString = response.body?.string() ?: ""
            Log.d(TAG, "Response: $responseString")

            if (!response.isSuccessful) {
                throw IOException("Failed to obtain signed upload URL: Code ${response.code} - ${response.message}")
            }

            val signedUrlResponse = gson.fromJson(responseString, SignedUrlResponse::class.java)
            val correlationId = signedUrlResponse.data.correlation_id
            val uploadUrl = signedUrlResponse.data.upload_url

            // API 2: Perform binary PUT request to upload the image file directly to S3
            Log.d(TAG, "--> PUT S3 Storage URL")
            Log.d(TAG, "Uploading ${file.length()} bytes of binary photo stream...")

            val putRequest = Request.Builder()
                .url(uploadUrl)
                .put(file.asRequestBody("image/jpeg".toMediaTypeOrNull()))
                .build()

            client.newCall(putRequest).execute().use { s3Response ->
                Log.d(TAG, "<-- ${s3Response.code} ${s3Response.message} S3 Storage URL")
                if (!s3Response.isSuccessful) {
                    throw IOException("Failed to upload binary image stream to S3: Code ${s3Response.code}")
                }
            }

            // API 3: Poll the state-fetching endpoint until the server reports FILTERS_READY
            Log.d(TAG, "--> GET $BASE_URL/state-fetching for correlationId: $correlationId")
            val stateUrl = "$BASE_URL/state-fetching?app_id=com.lyrebirdstudio.facelab&app_platform=ANDROID&correlation_id=$correlationId&operation_type=facelab"

            val stateRequest = Request.Builder()
                .url(stateUrl)
                .get()
                .header("User-Agent", "okhttp/4.12.0")
                .build()

            var attempts = 0
            var faceId = ""
            var imageId = ""

            while (attempts < 5) {
                attempts++
                try {
                    client.newCall(stateRequest).execute().use { stateResponse ->
                        val stateResponseBody = stateResponse.body?.string() ?: ""
                        Log.d(TAG, "<-- ${stateResponse.code} ${stateResponse.message} $BASE_URL/state-fetching (Attempt #$attempts)")
                        Log.d(TAG, "Response: $stateResponseBody")

                        if (stateResponse.isSuccessful) {
                            val stateResponseData = gson.fromJson(stateResponseBody, StateFetchingResponse::class.java)
                            val data = stateResponseData.data
                            val process = data?.process

                            if (process != null && process.state == "SUCCESS" && process.sub_state == "FILTERS_READY") {
                                val context = data.context
                                imageId = context.image_id
                                faceId = context.face_details.firstOrNull()?.face_id ?: "face_0"
                                Log.d(TAG, "State fetching completed. ImageId: $imageId, FaceId: $faceId")
                                return@withContext Triple(imageId, faceId, correlationId)
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error during state fetching attempt #$attempts", e)
                }
                delay(1500) // Polling tick interval
            }

            throw IOException("State fetching timed out. Server failed to report FILTERS_READY.")
        }
    }

    /**
     * Step 3: Trigger real AI image processing filter on Appstr Server.
     */
    suspend fun applyFilter(imageId: String, faceId: String, filterId: String, correlationId: String): String = withContext(Dispatchers.IO) {
        val requestBody = ApplyFilterRequest(
            correlation_id = correlationId,
            face_id = faceId,
            filter_id = filterId,
            image_id = imageId
        )
        val jsonRequest = gson.toJson(requestBody)

        Log.d(TAG, "--> POST $BASE_URL/apply-filter")
        Log.d(TAG, "Headers: [Content-Type: application/json, User-Agent: okhttp/4.12.0]")
        Log.d(TAG, "Body: $jsonRequest")

        val request = Request.Builder()
            .url("$BASE_URL/apply-filter")
            .post(jsonRequest.toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull()))
            .header("User-Agent", "okhttp/4.12.0")
            .build()

        client.newCall(request).execute().use { response ->
            Log.d(TAG, "<-- ${response.code} ${response.message} /apply-filter")
            val responseString = response.body?.string() ?: ""
            Log.d(TAG, "Response: $responseString")

            if (!response.isSuccessful) {
                throw IOException("Failed to apply AI filter: Code ${response.code} - ${response.message}")
            }

            // Return correlation_id directly to use as the polling key!
            return@withContext correlationId
        }
    }

    /**
     * Step 4: Poll state-fetching recursively using correlationId until signed_urls contains the processed result image!
     */
    suspend fun pollJobStatus(correlationId: String): String = withContext(Dispatchers.IO) {
        val stateUrl = "$BASE_URL/state-fetching?app_id=com.lyrebirdstudio.facelab&app_platform=ANDROID&correlation_id=$correlationId&operation_type=facelab"
        val request = Request.Builder()
            .url(stateUrl)
            .get()
            .header("User-Agent", "okhttp/4.12.0")
            .build()

        var attempts = 0
        while (attempts < 12) {
            attempts++
            Log.d(TAG, "--> GET $BASE_URL/state-fetching (Attempt #$attempts)")

            try {
                client.newCall(request).execute().use { response ->
                    val responseString = response.body?.string() ?: ""
                    Log.d(TAG, "<-- ${response.code} ${response.message} /state-fetching")
                    Log.d(TAG, "Response: $responseString")

                    if (response.isSuccessful) {
                        val result = gson.fromJson(responseString, StateFetchingResponse::class.java)
                        val signedUrls = result.data?.signed_urls

                        if (!signedUrls.isNullOrEmpty()) {
                            val finalUrl = signedUrls.first()
                            Log.d(TAG, "Job completed successfully. Target image URL: $finalUrl")
                            return@withContext finalUrl
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error during state-fetching poll attempt #$attempts", e)
            }
            delay(1500) // Poll interval delay
        }

        throw IOException("AI Generation Job timed out.")
    }
}
