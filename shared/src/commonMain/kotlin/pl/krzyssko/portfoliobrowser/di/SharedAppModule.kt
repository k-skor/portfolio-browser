package pl.krzyssko.portfoliobrowser.di

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import pl.krzyssko.portfoliobrowser.InfiniteColorPicker
import pl.krzyssko.portfoliobrowser.api.Api
import pl.krzyssko.portfoliobrowser.api.ApiRequestException
import pl.krzyssko.portfoliobrowser.api.AzureApi
import pl.krzyssko.portfoliobrowser.api.AzureSearchApi
import pl.krzyssko.portfoliobrowser.api.AzureTokenProvider
import pl.krzyssko.portfoliobrowser.api.GitHubApi
import pl.krzyssko.portfoliobrowser.api.getAzureTokenProvider
import pl.krzyssko.portfoliobrowser.auth.getPlatformAuth
import pl.krzyssko.portfoliobrowser.business.Login
import pl.krzyssko.portfoliobrowser.business.Onboarding
import pl.krzyssko.portfoliobrowser.business.ProjectDetails
import pl.krzyssko.portfoliobrowser.business.ProjectsList
import pl.krzyssko.portfoliobrowser.business.UserProfile
import pl.krzyssko.portfoliobrowser.db.Firestore
import pl.krzyssko.portfoliobrowser.db.getFirestore
import pl.krzyssko.portfoliobrowser.platform.Configuration
import pl.krzyssko.portfoliobrowser.platform.ConfigurationSaver
import pl.krzyssko.portfoliobrowser.platform.Logging
import pl.krzyssko.portfoliobrowser.platform.getConfiguration
import pl.krzyssko.portfoliobrowser.platform.getLogging
import pl.krzyssko.portfoliobrowser.repository.AzureSearchRepository
import pl.krzyssko.portfoliobrowser.repository.CategoriesRepository
import pl.krzyssko.portfoliobrowser.repository.FirestoreProjectRepository
import pl.krzyssko.portfoliobrowser.repository.GitHubProjectRepository
import pl.krzyssko.portfoliobrowser.repository.ProjectRepository
import pl.krzyssko.portfoliobrowser.repository.SearchRepository
import pl.krzyssko.portfoliobrowser.repository.UserRepository
import pl.krzyssko.portfoliobrowser.store.ProjectsQueryState
import pl.krzyssko.portfoliobrowser.store.StackColorMap
import pl.krzyssko.portfoliobrowser.auth.Auth as PlatformAuth

val NAMED_GITHUB = named("github")
val NAMED_FIRESTORE = named("firestore")
val NAMED_AZURE = named("azure")
val NAMED_AZURE_AUTH = named("azure_auth")

fun sharedAppModule() = module {
    includes(platformModule())

    single<Configuration> { getConfiguration(get()) } bind ConfigurationSaver::class

    single { GitHubApi(get(qualifier = NAMED_GITHUB), get()) } bind Api::class
    single { AzureSearchApi(get(qualifier = NAMED_AZURE), get()) } bind AzureApi::class

    factory(NAMED_GITHUB) { GitHubProjectRepository(get(), get()) } bind ProjectRepository::class
    factory(NAMED_GITHUB) { GitHubProjectRepository(get(), get()) } bind SearchRepository::class
    factory(NAMED_GITHUB) { GitHubProjectRepository(get(), get()) } bind UserRepository::class
    factory(NAMED_GITHUB) { GitHubProjectRepository(get(), get()) } bind CategoriesRepository::class

    factory(NAMED_FIRESTORE) { FirestoreProjectRepository(get(), get()) } bind ProjectRepository::class
    factory(NAMED_FIRESTORE) { FirestoreProjectRepository(get(), get()) } bind CategoriesRepository::class

    factory(NAMED_AZURE) { AzureSearchRepository(get(), get(qualifier = NAMED_FIRESTORE)) } bind SearchRepository::class

    single(NAMED_AZURE_AUTH) {
        HttpClient(CIO) {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                })
            }
            expectSuccess = true
        }
    }

    single<AzureTokenProvider> {
        val azureAuthClient = get<HttpClient>(qualifier = NAMED_AZURE_AUTH)
        getAzureTokenProvider(azureAuthClient, get())
    }
    
    single(NAMED_AZURE) {
        val provider = get<AzureTokenProvider>()
        val logging = get<Logging>()
        HttpClient(CIO) {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                })
            }
            expectSuccess = true
            install(Auth) {
                bearer {
                    loadTokens {
                        provider.tokens.value
                            .onFailure { logging.debug("Error getting the Azure token. ${it.message}") }
                            .getOrNull()
                    }
                    refreshTokens {
                        provider.refresh(oldTokens)
                        provider.tokens.value
                            .onFailure { logging.debug("Error refreshing the Azure token. ${it.message}") }
                            .getOrNull()
                    }
                }
            }
        }
    }
    
    single(NAMED_GITHUB) {
        HttpClient(CIO) {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                })
            }
            expectSuccess = true
            HttpResponseValidator {
                handleResponseExceptionWithRequest { cause, _ ->
                    throw ApiRequestException(cause)
                }
            }
        }
    }

    factory<Logging> { getLogging() }
    single<PlatformAuth> { getPlatformAuth(get()) }
    single<Firestore> { getFirestore() }
    single<InfiniteColorPicker> { (colorMap: StackColorMap?) -> InfiniteColorPicker(colorMap ?: emptyMap()) }
    factory<ProjectsList> { (coroutineScope: CoroutineScope) ->
        ProjectsList(
            coroutineScope,
            get()
        )
    }
    factory<ProjectDetails> { (coroutineScope: CoroutineScope, selected: Flow<ProjectsQueryState.DetailsSelected?>) ->
        ProjectDetails(
            coroutineScope,
            Dispatchers.IO,
            get(qualifier = NAMED_FIRESTORE),
            get(),
            get(),
            get(),
            selected
        )
    }
    factory<Onboarding> { (coroutineScope: CoroutineScope) ->
        Onboarding(
            coroutineScope,
            Dispatchers.IO,
            get(),
            get(),
            get(qualifier = NAMED_GITHUB),
            get(qualifier = NAMED_GITHUB)
        )
    }

    single<Login> {
        Login(
            Dispatchers.IO,
            get(),
            get(),
            get(qualifier = NAMED_GITHUB)
        )
    }
    factory<UserProfile> { (coroutineScope: CoroutineScope) ->
        UserProfile(
            coroutineScope,
            Dispatchers.IO,
            get(),
            get()
        )
    }
}
