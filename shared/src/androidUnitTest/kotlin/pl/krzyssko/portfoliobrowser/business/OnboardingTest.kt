package pl.krzyssko.portfoliobrowser.business

import com.liftric.kvault.KVault
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import pl.krzyssko.portfoliobrowser.auth.Auth
import pl.krzyssko.portfoliobrowser.auth.EmailProviderId
import pl.krzyssko.portfoliobrowser.data.Account
import pl.krzyssko.portfoliobrowser.data.Follower
import pl.krzyssko.portfoliobrowser.data.Provider
import pl.krzyssko.portfoliobrowser.data.Source
import pl.krzyssko.portfoliobrowser.data.User
import pl.krzyssko.portfoliobrowser.data.UserInfo
import pl.krzyssko.portfoliobrowser.db.Firestore
import pl.krzyssko.portfoliobrowser.db.QueryPagedResult
import pl.krzyssko.portfoliobrowser.db.transfer.ProfileDto
import pl.krzyssko.portfoliobrowser.db.transfer.ProjectDto
import pl.krzyssko.portfoliobrowser.navigation.Route
import pl.krzyssko.portfoliobrowser.platform.Config
import pl.krzyssko.portfoliobrowser.platform.Configuration
import pl.krzyssko.portfoliobrowser.store.OnboardingState
import pl.krzyssko.portfoliobrowser.store.UserSideEffects
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OnboardingTest {

    @Test
    fun firstTimeSignUpWithUnverifiedEmailSendsEmailMonitorsAndShowsDialogUntilVerified() = runBlocking {
        val scope = CoroutineScope(Job() + Dispatchers.Unconfined)
        val auth = FakeAuth(
            initialUser = UserInfo(uid = "user-1", isAnonymous = false, isEmailVerified = false),
            email = "test@example.com",
            emailProvider = true
        )
        val firestore = FakeFirestore(existingUsers = mutableSetOf())
        val onboarding = Onboarding(scope, Dispatchers.Unconfined, auth, firestore)

        val states = mutableListOf<OnboardingState>()
        val sideEffects = mutableListOf<UserSideEffects>()
        val stateJob = launch(Dispatchers.Unconfined) { onboarding.container.refCountStateFlow.collect { states += it } }
        val effectJob = launch(Dispatchers.Unconfined) { onboarding.container.refCountSideEffectFlow.collect { sideEffects += it } }

        withTimeout(2000) {
            onboarding.container.refCountStateFlow.first { it is OnboardingState.AwaitingEmailVerification }
        }

        assertTrue(firestore.createdProfiles.contains("user-1"))
        assertEquals(1, auth.sendVerificationCount)
        assertTrue(auth.monitorStarted)
        assertFalse(auth.monitorStopped)
        assertTrue(
            sideEffects.any {
                it is UserSideEffects.NavigateTo && it.route == Route.EmailVerification && !it.popFromBackStack
            }
        )
        assertTrue(
            sideEffects.any {
                it is UserSideEffects.BottomSheet && it.message.contains("verification link", ignoreCase = true)
            }
        )

        auth.markEmailVerified()

        withTimeout(2000) {
            onboarding.container.refCountStateFlow.first { it is OnboardingState.ImportSourceAvailable }
        }

        assertTrue(auth.monitorStopped)
        val popIndex = sideEffects.indexOfFirst {
            it is UserSideEffects.NavigateTo && it.route == Route.EmailVerification && it.popFromBackStack
        }
        val importIndex = sideEffects.indexOfFirst {
            it is UserSideEffects.NavigateTo && it.route == Route.ProviderImport && !it.popFromBackStack
        }
        assertTrue(popIndex >= 0)
        assertTrue(importIndex > popIndex)

        stateJob.cancel()
        effectJob.cancel()
        scope.cancel()
    }

    @Test
    fun existingUserWithUnverifiedEmailShowsDialogAndProceedsToListOnceVerified() = runBlocking {
        val scope = CoroutineScope(Job() + Dispatchers.Unconfined)
        val auth = FakeAuth(
            initialUser = UserInfo(uid = "user-2", isAnonymous = false, isEmailVerified = false),
            email = "existing@example.com",
            emailProvider = true
        )
        val firestore = FakeFirestore(
            existingUsers = mutableSetOf("user-2"),
            syncTimestamps = mapOf("user-2" to 12345L)
        )
        val onboarding = Onboarding(scope, Dispatchers.Unconfined, auth, firestore)

        val sideEffects = mutableListOf<UserSideEffects>()
        val effectJob = launch(Dispatchers.Unconfined) { onboarding.container.refCountSideEffectFlow.collect { sideEffects += it } }

        withTimeout(2000) {
            onboarding.container.refCountStateFlow.first { it is OnboardingState.AwaitingEmailVerification }
        }

        assertEquals(0, auth.sendVerificationCount)
        assertTrue(auth.monitorStarted)
        assertTrue(
            sideEffects.any {
                it is UserSideEffects.NavigateTo && it.route == Route.EmailVerification && !it.popFromBackStack
            }
        )

        auth.markEmailVerified()

        withTimeout(2000) {
            onboarding.container.refCountStateFlow.first { it is OnboardingState.OnboardingCompleted }
        }

        assertTrue(auth.monitorStopped)
        val popIndex = sideEffects.indexOfFirst {
            it is UserSideEffects.NavigateTo && it.route == Route.EmailVerification && it.popFromBackStack
        }
        val listIndex = sideEffects.indexOfFirst {
            it is UserSideEffects.NavigateTo && it.route == Route.List && !it.popFromBackStack
        }
        assertTrue(popIndex >= 0)
        assertTrue(listIndex > popIndex)

        effectJob.cancel()
        scope.cancel()
    }

    @Test
    fun firstTimeSignUpWithAlreadyVerifiedUserSkipsVerificationEmailAndDialog() = runBlocking {
        val scope = CoroutineScope(Job() + Dispatchers.Unconfined)
        val auth = FakeAuth(
            initialUser = UserInfo(uid = "user-3", isAnonymous = false, isEmailVerified = true),
            email = "verified@example.com",
            emailProvider = false
        )
        val firestore = FakeFirestore(existingUsers = mutableSetOf())
        val onboarding = Onboarding(scope, Dispatchers.Unconfined, auth, firestore)

        val sideEffects = mutableListOf<UserSideEffects>()
        val effectJob = launch(Dispatchers.Unconfined) { onboarding.container.refCountSideEffectFlow.collect { sideEffects += it } }

        withTimeout(2000) {
            onboarding.container.refCountStateFlow.first { it is OnboardingState.ImportSourceAvailable }
        }

        assertEquals(0, auth.sendVerificationCount)
        assertFalse(auth.monitorStarted)
        assertFalse(
            sideEffects.any { it is UserSideEffects.NavigateTo && it.route == Route.EmailVerification }
        )
        assertTrue(
            sideEffects.any { it is UserSideEffects.NavigateTo && it.route == Route.ProviderImport }
        )

        effectJob.cancel()
        scope.cancel()
    }

    @Test
    fun signOutWhileAwaitingVerificationStopsMonitorAndDismissesDialog() = runBlocking {
        val scope = CoroutineScope(Job() + Dispatchers.Unconfined)
        val auth = FakeAuth(
            initialUser = UserInfo(uid = "user-4", isAnonymous = false, isEmailVerified = false),
            email = "signout@example.com",
            emailProvider = true
        )
        val firestore = FakeFirestore(existingUsers = mutableSetOf("user-4"))
        val onboarding = Onboarding(scope, Dispatchers.Unconfined, auth, firestore)

        val sideEffects = mutableListOf<UserSideEffects>()
        val effectJob = launch(Dispatchers.Unconfined) { onboarding.container.refCountSideEffectFlow.collect { sideEffects += it } }

        withTimeout(2000) {
            onboarding.container.refCountStateFlow.first { it is OnboardingState.AwaitingEmailVerification }
        }

        auth.signOut()

        withTimeout(2000) {
            onboarding.container.refCountStateFlow.first { it is OnboardingState.Initialized }
        }

        assertTrue(auth.monitorStopped)
        assertTrue(
            sideEffects.any {
                it is UserSideEffects.NavigateTo && it.route == Route.EmailVerification && it.popFromBackStack
            }
        )

        effectJob.cancel()
        scope.cancel()
    }

    private class FakeConfiguration : Configuration() {
        override val vault: KVault
            get() = throw UnsupportedOperationException("Not needed in unit tests")
        override var config: Config = Config()
    }

    private class FakeAuth(
        initialUser: UserInfo?,
        private val email: String?,
        private val emailProvider: Boolean
    ) : Auth(FakeConfiguration()) {

        private val _userFlow = MutableStateFlow(initialUser)
        var sendVerificationCount = 0
        var monitorStarted = false
        var monitorStopped = false

        fun markEmailVerified() {
            val current = _userFlow.value ?: return
            _userFlow.value = current.copy(isEmailVerified = true)
        }

        override suspend fun sendEmailVerificationFlow(
            onSuccess: suspend () -> Unit,
            onError: suspend () -> Unit
        ) {
            sendVerificationCount++
            onSuccess()
        }

        override fun startEmailVerificationMonitor(intervalMs: Long) {
            monitorStarted = true
        }

        override fun stopEmailVerificationMonitor() {
            monitorStopped = true
        }

        override val isUserSignedIn: Boolean
            get() = _userFlow.value != null

        override val userAccount: Account?
            get() = _userFlow.value?.let {
                Account(
                    id = it.uid,
                    name = "Test User",
                    email = email,
                    avatarUrl = null,
                    isEmailVerified = it.isEmailVerified,
                    anonymous = it.isAnonymous
                )
            }

        override val userInfo: UserInfo?
            get() = _userFlow.value

        override val providerData: List<Provider>?
            get() = if (emailProvider) {
                listOf(Provider(EmailProviderId, _userFlow.value?.uid.orEmpty(), "Test User", email, null))
            } else {
                emptyList()
            }

        override val hasGitHubProvider: Boolean = !emailProvider
        override val hasEmailProvider: Boolean = emailProvider
        override val userState: StateFlow<UserInfo?> = _userFlow

        override fun userFlow(): Flow<UserInfo?> = _userFlow

        override suspend fun signInAnonymous(): User? = null
        override suspend fun signInWithGitHub(uiHandler: Any?, token: String?, refresh: Boolean): User? = null
        override suspend fun signInLinkWithGitHub(uiHandler: Any?): User? = null
        override suspend fun createWithEmail(uiHandler: Any?, login: String, password: String): User? = null
        override suspend fun signInWithEmail(uiHandler: Any?, login: String, password: String): User? = null
        override suspend fun linkWithProvider(token: String): User? = null
        override suspend fun linkWithProvider(login: String, password: String): User? = null
        override fun signOut() {
            _userFlow.value = null
        }

        override suspend fun delete() {
            _userFlow.value = null
        }
    }

    private class FakeFirestore(
        private val existingUsers: MutableSet<String>,
        private val syncTimestamps: Map<String, Long> = emptyMap()
    ) : Firestore {
        val createdProfiles = mutableSetOf<String>()

        override suspend fun hasUser(uid: String): Boolean = uid in existingUsers

        override suspend fun getProfile(uid: String): ProfileDto? = null
        override fun observeProfile(uid: String): Flow<ProfileDto?> = MutableStateFlow(null)

        override suspend fun createProfile(uid: String, profile: ProfileDto) {
            existingUsers += uid
            createdProfiles += uid
        }

        override suspend fun createProjects(): String = ""
        override suspend fun syncProjects(uid: String, projectsList: List<ProjectDto>, source: Source) {}
        override suspend fun getProjects(cursor: Any?, uid: String, category: String?): QueryPagedResult<ProjectDto> =
            QueryPagedResult(MutableStateFlow(emptyList()), emptyList(), null)

        override suspend fun getProject(uid: String, ownerId: String, projectId: String): ProjectDto? = null
        override fun observeProject(uid: String, ownerId: String, projectId: String): Flow<ProjectDto?> =
            MutableStateFlow(null)

        override suspend fun updateProject(uid: String, id: String?, project: ProjectDto) {}
        override suspend fun toggleFollowProject(uid: String, id: String, follower: Follower, toggle: Boolean) {}
        override suspend fun getFavoriteProjects(cursor: Any?, uid: String): QueryPagedResult<ProjectDto> =
            QueryPagedResult(MutableStateFlow(emptyList()), emptyList(), null)

        override suspend fun getSearchResults(documentIds: List<String>): List<ProjectDto> = emptyList()
        override suspend fun searchProjects(phrase: String, cursor: Any?, uid: String): QueryPagedResult<ProjectDto> =
            QueryPagedResult(MutableStateFlow(emptyList()), emptyList(), null)

        override suspend fun getLastSyncTimestampForSource(uid: String, source: Source): Long? =
            syncTimestamps[uid]
    }
}
