package pl.krzyssko.portfoliobrowser.api

import io.ktor.client.HttpClient
import io.ktor.client.plugins.auth.providers.BearerTokens
import kotlinx.coroutines.flow.StateFlow
import pl.krzyssko.portfoliobrowser.platform.Configuration

class IosAzureTokenProvider : AzureTokenProvider {
    override val tokens: StateFlow<Result<BearerTokens?>> get() = TODO("Not yet implemented")
    override suspend fun initialize(): Unit = TODO("Not yet implemented")
    override suspend fun refresh(oldTokens: BearerTokens?) {
        TODO("Not yet implemented")
    }
}

actual fun getAzureTokenProvider(httpClient: HttpClient, configuration: Configuration): AzureTokenProvider =
    IosAzureTokenProvider()
