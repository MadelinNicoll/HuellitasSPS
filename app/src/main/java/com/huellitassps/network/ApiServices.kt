package com.huellitassps.network

import com.huellitassps.model.CrearMascotaRequest
import com.huellitassps.model.EspecieDto
import com.huellitassps.model.ImagenBase64Request
import com.huellitassps.model.MascotaDto
import com.huellitassps.model.MediaUploadResponse
import com.huellitassps.model.MascotasPagedResponse
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @GET("api/mascotas")
    suspend fun getMascotas(
        @Query("search") search: String? = null,
        @Query("especieId") especieId: Int? = null,
        @Query("estado") estado: String? = null,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 20
    ): Response<MascotasPagedResponse>

    @GET("api/mascotas/{id}")
    suspend fun getMascotaById(@Path("id") id: Int): Response<MascotaDto>

    @POST("api/mascotas")
    suspend fun crearMascota(@Body request: CrearMascotaRequest): Response<MascotaDto>

    @PUT("api/mascotas/{id}")
    suspend fun actualizarMascota(
        @Path("id") id: Int,
        @Body request: CrearMascotaRequest
    ): Response<MascotaDto>

    @PUT("api/mascotas/{id}/imagen-base64")
    suspend fun subirImagenBase64(
        @Path("id") id: Int,
        @Body request: ImagenBase64Request
    ): Response<MediaUploadResponse>

    @Multipart
    @PUT("api/mascotas/{id}/video")
    suspend fun subirVideo(
        @Path("id") id: Int,
        @Part file: MultipartBody.Part
    ): Response<MediaUploadResponse>

    @GET("api/especies")
    suspend fun getEspecies(): Response<List<EspecieDto>>
}