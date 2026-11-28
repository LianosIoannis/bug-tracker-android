package com.example.bug_tracker_android.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

interface IssueApi {
    @GET("issues")
    suspend fun fetchIssues(): List<IssueDto>

    @PUT("issues/{id}")
    suspend fun putIssue(@Path("id") id: String, @Body issue: IssueDto)

    @DELETE("issues/{id}")
    suspend fun deleteIssue(@Path("id") id: String)
}
