package pl.krzyssko.portfoliobrowser.business

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.orbitmvi.orbit.annotation.OrbitExperimental
import pl.krzyssko.portfoliobrowser.auth.Auth
import pl.krzyssko.portfoliobrowser.auth.BaseAuth
import pl.krzyssko.portfoliobrowser.data.Profile.Companion.DefaultProfile
import pl.krzyssko.portfoliobrowser.data.Project
import pl.krzyssko.portfoliobrowser.data.Source
import pl.krzyssko.portfoliobrowser.db.Firestore
import pl.krzyssko.portfoliobrowser.db.transfer.ProjectDto
import pl.krzyssko.portfoliobrowser.db.transfer.toDto
import pl.krzyssko.portfoliobrowser.navigation.Route
import pl.krzyssko.portfoliobrowser.navigation.ViewType
import pl.krzyssko.portfoliobrowser.navigation.toRoute
import pl.krzyssko.portfoliobrowser.repository.CategoriesRepository
import pl.krzyssko.portfoliobrowser.repository.ProjectRepository
import pl.krzyssko.portfoliobrowser.store.OnboardingState
import pl.krzyssko.portfoliobrowser.store.OrbitStore
import pl.krzyssko.portfoliobrowser.store.UserSideEffects
import pl.krzyssko.portfoliobrowser.store.onCreate
import pl.krzyssko.portfoliobrowser.store.UserSideEffects.BottomSheet

interface ImportSource {
    suspend fun totalItems(): Int
    fun importFlow(): Flow<Project>
}

class GitHubSource(private val repository: ProjectRepository, categoriesRepository: CategoriesRepository) : ImportSource {

    override suspend fun totalItems() = repository.fetchTotalProjectsSize().getOrNull() ?: -1

    override fun importFlow() = flow {
        var isLastPage = false
        while (!isLastPage && currentCoroutineContext().isActive) {
            val page = repository.nextPage(repository.pagingState.paging.nextPageKey)
            val projects = page.getOrThrow()
            projects.forEach { project ->
                val stack = repository.fetchStack(project.name)
                emit(project.copy(stack = stack.getOrThrow()))
            }
            isLastPage = repository.pagingState.paging.isLastPage || projects.isEmpty()
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class Onboarding(
    coroutineScope: CoroutineScope,
    private val dispatcherIO: CoroutineDispatcher,
    private val auth: BaseAuth,
    private val firestore: Firestore,
    private val repository: ProjectRepository,
    private val categoriesRepository: CategoriesRepository
) : OrbitStore<OnboardingState>(OnboardingState.Initialized) {
    private val projectsList: MutableList<ProjectDto> = mutableListOf()
    private var checkJob: Job? = null
    private var importJob: Job? = null
    private var saveJob: Job? = null

    init {
        storeConfig(coroutineScope) {
            onCreate {
                repeatOnSubscription {
                    coroutineScope {
                        launch {
                            auth.userState
                                .map {
                                    if (it != null && !it.isAnonymous) {
                                        it.uid
                                    } else {
                                        null
                                    }
                                }
                                .collectLatest {
                                    if (it != null) {
                                        check(it)
                                    } else {
                                        auth.stopEmailVerificationMonitor()
                                        if (state is OnboardingState.AwaitingEmailVerification) {
                                            postSideEffect(
                                                UserSideEffects.NavigateTo(
                                                    Route.EmailVerification
                                                )
                                            )
                                        }
                                    }
                                        reduce {
                                            OnboardingState.Initialized
                                        }
                                    }
                                }
                        }
                        launch {
                            stateFlow.collect(::handleInternalState)
                        }
                    }
            }
        }
    }

    @OptIn(OrbitExperimental::class)
    suspend fun handleInternalState(state: OnboardingState) = subIntent {
        when (state) {
            is OnboardingState.FirstTimeSignUp -> {
                create()
            }

            is OnboardingState.FirstTimeSignUpCompleted,
            is OnboardingState.ProfileExists -> {
                start()
            }

            is OnboardingState.Error -> {
                postSideEffect(UserSideEffects.NavigateTo(state.reason.toRoute()))
                postSideEffect(UserSideEffects.Error(state.reason))
                cancel()
            }

            is OnboardingState.AwaitingEmailVerification -> {
                postSideEffect(UserSideEffects.NavigateTo(Route.EmailVerification))
            }
            else -> {}
        }
    }

    @OptIn(OrbitExperimental::class)
    suspend fun check(userId: String) = subIntent {
        val hasUser = profileExists(userId).await()
        var createdUserName: String? = null
        if (!hasUser) {
            reduce {
                OnboardingState.FirstTimeSignUp
            }
            createProfileSub(userId) { userName ->
                createdUserName = userName
            }
            if (createdUserName == null) {
                return@subIntent
            }
        }

        val isNewUser = !hasUser
        auth.userFlow()
            .map { it?.isEmailVerified }
            .distinctUntilChanged()
            .collectLatest { isVerified ->
                when (isVerified) {
                    true -> completeVerificationAndStart(isNewUser, createdUserName)
                    false -> {
                        val canVerifyEmail = auth.hasEmailProvider || !auth.userAccount?.email.isNullOrBlank()
                        if (canVerifyEmail) {
                            reduce {
                                OnboardingState.AwaitingEmailVerification
                            }
                            auth.startEmailVerificationMonitor()
                            postSideEffect(UserSideEffects.NavigateTo(Route.EmailVerification))
                        } else {
                            completeVerificationAndStart(isNewUser, createdUserName)
                        }
                    }
                    null -> {
                        auth.stopEmailVerificationMonitor()
                    }
                }
            }
    }

    @OptIn(OrbitExperimental::class)
    private suspend fun completeVerificationAndStart(isNewUser: Boolean, createdUserName: String?) = subIntent {
        val wasAwaiting = state is OnboardingState.AwaitingEmailVerification
        auth.stopEmailVerificationMonitor()
        if (wasAwaiting) {
            postSideEffect(
                UserSideEffects.NavigateTo(
                    Route.EmailVerification
                )
            )
        }
        if (state !is OnboardingState.OnboardingCompleted) {
            reduce {
                if (isNewUser && createdUserName != null) {
                    OnboardingState.FirstTimeSignUpCompleted(userName = createdUserName)
                } else {
                    OnboardingState.ProfileExists
                }
            }
            startSub()
        }
    }

    fun create() = intent {
        val userId = auth.userAccount?.id.orEmpty()
        val hasUser = auth.userAccount?.id?.let {
            profileExists(it).await()
        } ?: false
        if (!hasUser) {
            createProfileSub(userId) { userName ->
                reduce {
                    OnboardingState.FirstTimeSignUpCompleted(userName = userName)
                }
            }
        }
    }

    @OptIn(OrbitExperimental::class)
    private suspend fun createProfileSub(
        userId: String,
        onSuccess: suspend (String) -> Unit
    ) = subIntent {
        val alias = auth.providerData?.firstNotNullOfOrNull { it.name }
        val avatarUrl = auth.providerData?.firstNotNullOfOrNull { it.photoUrl }
        val profile = DefaultProfile.copy(
            alias = alias,
            avatarUrl = avatarUrl
        )
        val result = runCatching {
            withContext(dispatcherIO) {
                firestore.createProfile(userId, profile.toDto())
            }
        }
        if (result.isSuccess) {
            if (auth.userInfo?.isEmailVerified == false && !auth.userAccount?.email.isNullOrBlank()) {
                auth.sendEmailVerificationFlow(
                    // TODO: How to get string values from resource?
                    onSuccess = { postSideEffect(BottomSheet("The verification link has been sent to your email address")) },
                    onError = { postSideEffect(BottomSheet("Failed to send the verification link")) }
                )
            }
            onSuccess(profile.alias ?: "${profile.firstName} ${profile.lastName}")
        } else {
            reduce {
                OnboardingState.Error(result.exceptionOrNull())
            }
        }
    }

    private suspend fun profileExists(userId: String): Deferred<Boolean> {
        return withContext(dispatcherIO) {
            async {
                firestore.hasUser(userId)
            }
        }
    }

    fun start() = intent {
        startSub()
    }

    @OptIn(OrbitExperimental::class)
    private suspend fun startSub() = subIntent {
        if (!auth.isUserSignedIn) {
            return@subIntent
        }
        val hasTimestamp = withContext(dispatcherIO) {
            firestore.getLastSyncTimestampForSource(auth.userAccount!!.id, Source.GitHub) != null
        }
        if (!hasTimestamp) {
            reduce {
                OnboardingState.ImportSourceAvailable
            }
            postSideEffect(UserSideEffects.NavigateTo(Route.ProviderImport))
        } else {
            reduce {
                OnboardingState.OnboardingCompleted
            }
            postSideEffect(UserSideEffects.NavigateTo(Route.List))
        }
    }

    fun confirm() = intent {
        reduce {
            OnboardingState.ImportConfirmed
        }
        postSideEffect(UserSideEffects.NavigateTo(Route.Login(ViewType.SourceSelection)))
    }

    fun cancel() = intent {
        saveJob?.join()
        importJob?.cancel()
        reduce {
            OnboardingState.Initialized
        }
    }

    @OptIn(OrbitExperimental::class, ExperimentalCoroutinesApi::class)
    fun import(uiHandler: Any?, source: Source) = intent {
        val sourceProvider: ImportSource = when (source) {
            Source.GitHub -> GitHubSource(repository, categoriesRepository)
        }

        with(sourceProvider) {
            importJob = coroutineScope {
                launch {
                    val totalItems = withContext(dispatcherIO) {
                        val user = auth.startSignInFlow(
                            uiHandler = uiHandler,
                            providerType = Auth.LoginMethod.GitHub,
                            refresh = true
                        )
                        if (user == null) {
                            reduce {
                                OnboardingState.Error(IllegalStateException("User not signed in."))
                            }
                            -1
                        } else {
                            reduce {
                                OnboardingState.ImportStarted
                            }
                            totalItems()
                        }
                    }
                    if (totalItems < 0) {
                        return@launch
                    }
                    importFlow()
                        .flowOn(dispatcherIO)
                        .onStart {
                            projectsList.clear()
                            reduce {
                                OnboardingState.ImportProgress(total = totalItems)
                            }
                        }
                        .map { it.toDto() }
                        .onEach {
                            projectsList += it
                            reduce {
                                (state as OnboardingState.ImportProgress).copy(
                                    progress = projectsList.size,
                                    displayName = it.name
                                )
                            }
                        }
                        .catch {
                            reduce {
                                OnboardingState.Error(it)
                            }
                        }
                        .onCompletion {
                            if (it == null) {
                                saveJob = coroutineScope {
                                    launch {
                                        save(projectsList, Source.GitHub)
                                    }
                                }
                            }
                            importJob = null
                            saveJob?.join()
                            saveJob = null

                            reduce {
                            OnboardingState.ImportStarted
                        }
                    }
                    .collect()
                }
            }
        }
    }

    @OptIn(OrbitExperimental::class)
    private suspend fun save(projectsList: List<ProjectDto>, source: Source) = subIntent {
        val result = runCatching {
            withContext(dispatcherIO) {
                val userId = auth.userAccount!!.id
                firestore.syncProjects(
                    userId,
                    projectsList,
                    source
                )
            }
        }
        when {
            result.isSuccess -> {
                reduce {
                    OnboardingState.OnboardingCompleted
                }
                postSideEffect(UserSideEffects.NavigateTo(Route.List))
            }
            result.isFailure -> {
                reduce {
                    OnboardingState.Error(result.exceptionOrNull())
                }
            }
        }
    }
}
