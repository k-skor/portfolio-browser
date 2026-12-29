package pl.krzyssko.portfoliobrowser.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.request.forms.submitForm
import io.ktor.http.Parameters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pl.krzyssko.portfoliobrowser.platform.Configuration

class AndroidAzureTokenProvider(
    private val httpClient: HttpClient,
    private val configuration: Configuration
) : AzureTokenProvider {

    private val _tokens = MutableStateFlow<Result<BearerTokens?>>(Result.success(BearerTokens(
        accessToken = configuration.data.azureApiToken.orEmpty(),
        refreshToken = configuration.data.azureApiToken
    )))
    override val tokens: StateFlow<Result<BearerTokens?>> = _tokens.asStateFlow()

    init {
        configuration.data.copy(azureApiToken = null, azureApiRefreshToken = null).also {
            configuration.update(it)
        }
    }

    override suspend fun initialize() {
        _tokens.emit(getAccessToken())
    }

    override suspend fun refresh(oldTokens: BearerTokens?) {
        _tokens.emit(getRefreshToken(oldTokens))
    }

    private suspend fun getAccessToken(): Result<BearerTokens> {
        val tenantId = configuration.data.azureTenantId ?: return Result.failure(
            IllegalArgumentException("Missing Azure TenantId.")
        )
        val clientId = configuration.data.azureClientId ?: return Result.failure(
            IllegalArgumentException("Missing Azure ClientId.")
        )
        val clientSecret = configuration.data.azureClientSecret ?: return Result.failure(
            IllegalArgumentException("Missing Azure ClientSecret.")
        )
        val scope = configuration.data.azureScope ?: return Result.failure(
            IllegalArgumentException("Missing Azure Scope.")
        )

        val url = "https://login.microsoftonline.com/$tenantId/oauth2/v2.0/token"

        return runCatching {
            val res = httpClient.submitForm(
                url = url,
                formParameters = Parameters.build {
                    append("client_id", clientId)
                    append("scope", scope)
                    append("client_secret", clientSecret)
                    append("grant_type", "client_credentials")
                }
            )

            val response: AzureTokenResponse = res.body()

            configuration.update(configuration.data.copy(
                azureApiToken = response.accessToken,
                azureApiRefreshToken = response.refreshToken
            ))

            BearerTokens(response.accessToken, response.refreshToken)
        }
    }

    private suspend fun getRefreshToken(oldTokens: BearerTokens?): Result<BearerTokens> {
        val tenantId = configuration.data.azureTenantId ?: return Result.failure(
            IllegalArgumentException("Missing Azure TenantId.")
        )
        val clientId = configuration.data.azureClientId ?: return Result.failure(
            IllegalArgumentException("Missing Azure ClientId.")
        )

        val url = "https://login.microsoftonline.com/$tenantId/oauth2/v2.0/token"

        return runCatching {
            val res = httpClient.submitForm(
                url = url,
                formParameters = Parameters.build {
                    append("grant_type", "refresh_token")
                    append("client_id", clientId)
                    oldTokens?.refreshToken?.let {
                        append("refresh_token", it)
                    }
                }
            )

            val response: AzureTokenResponse = res.body()

            configuration.update(configuration.data.copy(
                azureApiToken = response.accessToken,
                azureApiRefreshToken = response.refreshToken
            ))

            BearerTokens(response.accessToken, response.refreshToken)
        }
    }
}

actual fun getAzureTokenProvider(httpClient: HttpClient, configuration: Configuration): AzureTokenProvider =
    AndroidAzureTokenProvider(httpClient, configuration)