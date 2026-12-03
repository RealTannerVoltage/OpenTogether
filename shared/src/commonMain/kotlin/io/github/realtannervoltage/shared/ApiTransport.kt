package io.github.realtannervoltage.shared

interface ApiTransport {
    suspend fun execute(
        url: String,
        method: String,
        bearerToken: String,
        body: String?,
    ): String
}

expect fun createApiTransport(): ApiTransport
