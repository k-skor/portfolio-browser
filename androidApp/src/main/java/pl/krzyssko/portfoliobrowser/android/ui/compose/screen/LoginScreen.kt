package pl.krzyssko.portfoliobrowser.android.ui.compose.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pl.krzyssko.portfoliobrowser.android.R
import pl.krzyssko.portfoliobrowser.android.ui.compose.widget.AppTitle
import pl.krzyssko.portfoliobrowser.android.ui.icons.VisibilityOffIcon
import pl.krzyssko.portfoliobrowser.android.ui.theme.AppTheme
import pl.krzyssko.portfoliobrowser.auth.EmailValidator
import pl.krzyssko.portfoliobrowser.data.Source
import pl.krzyssko.portfoliobrowser.navigation.ViewType
import pl.krzyssko.portfoliobrowser.shared.src.main.ui.icons.VisibilityIcon

interface LoginActions {
    fun onGitHubSignIn()
    fun onGitHubSignOut()
    fun onGitHubLink()
    fun onEmailCreate(login: String, password: String)
    fun onEmailSignIn(login: String, password: String)
    fun onDeleteAccount()
    fun onValidatePassword(password: String): Boolean
}

interface ImportActions {
    fun importFromSource(source: Source)
    fun cancelImport()
}

enum class Error {
    Empty,
    RequirementsNotMet,
    Confirmation
}

@Composable
fun Divider() {
    HorizontalDivider(
        Modifier
            .fillMaxWidth()
            .padding(start = 32.dp, end = 32.dp))
}

@Composable
fun LoginContent(modifier: Modifier = Modifier, viewType: ViewType, isSignedIn: Boolean, actions: LoginActions, welcomeActions: WelcomeActions, importActions: ImportActions) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .imePadding()
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AppTitle()
            if (isSignedIn && viewType != ViewType.SourceSelection) {
                Text("You are currently signed in.", Modifier.padding(vertical = 16.dp))
                Column(Modifier.fillMaxWidth(0.5f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Button(onClick = {
                        actions.onGitHubSignOut()
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Sign out")
                    }
                    Button(onClick = {
                        actions.onDeleteAccount()
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Delete account")
                    }
                }
                return
            }
            when (viewType) {
                ViewType.Login -> {
                    Text("Login to your account via:", Modifier.padding(vertical = 16.dp))
                }
                ViewType.Register -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Sign up to your account via:")
                        Text("Signing up via GitHub will allow you to directly download your project libraries.")
                    }
                }
                ViewType.SourceSelection -> {
                    Text("Select source to import projects:", Modifier.padding(vertical = 16.dp))
                }
            }
            Column(Modifier.fillMaxWidth(0.5f), horizontalAlignment = Alignment.CenterHorizontally) {
                Button(onClick = {
                    if (viewType == ViewType.SourceSelection) {
                        importActions.importFromSource(Source.GitHub)
                    } else {
                        actions.onGitHubSignIn()
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = "GitHub")
                        Text(" GitHub")
                    }
                }
            }
        }

        when (viewType) {
            ViewType.Login -> LoginFlowScreen(actions = actions)
            ViewType.Register -> RegisterFlowScreen(actions = actions)
            else -> { }
        }

        Column(
            Modifier
                .wrapContentHeight()
                .padding(bottom = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Divider()
            when (viewType) {
                ViewType.Login -> {
                    Row {
                        Text("Don't have an account? ", modifier = Modifier.alignByBaseline())
                        TextButton({
                            welcomeActions.onRegister()
                        }, modifier = Modifier.alignByBaseline()) {
                            Text("Sign up now", Modifier.alignByBaseline())
                        }
                    }
                }
                ViewType.Register -> {
                    Row {
                        TextButton({
                            welcomeActions.onGuestSignIn()
                        }, modifier = Modifier.alignByBaseline()) {
                            Text("Continue as a guest")
                        }
                        Text(" or ", Modifier.alignByBaseline())
                        TextButton({
                            welcomeActions.onLogin()
                        }, modifier = Modifier.alignByBaseline()) {
                            Text("Log in")
                        }
                    }
                }
                ViewType.SourceSelection -> {
                    Row {
                        Text("Or ", modifier = Modifier.alignByBaseline())
                        TextButton({
                            importActions.cancelImport()
                        }, modifier = Modifier.alignByBaseline()) {
                            Text("skip", Modifier.padding(0.dp))
                        }
                        Text(" this step.", modifier = Modifier.alignByBaseline())
                    }
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    viewType: ViewType,
    isSignedIn: Boolean,
    actions: LoginActions,
    welcomeActions: WelcomeActions,
    importActions: ImportActions
) {
    //Box(
    //    modifier = modifier
    //) {
    //}
    Column(modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.surface)) {
        LoginContent(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            viewType,
            isSignedIn,
            actions,
            welcomeActions,
            importActions
        )
    }
}

@Composable
fun LoginFlowScreen(modifier: Modifier = Modifier, actions: LoginActions) {
    EmailForm(modifier, false, actions)
}

@Composable
fun RegisterFlowScreen(modifier: Modifier = Modifier, actions: LoginActions) {
    EmailForm(modifier, isRegisterFlow = true, actions = actions)
}

@Composable
fun EmailForm(modifier: Modifier = Modifier, isRegisterFlow: Boolean, actions: LoginActions) {
    Column(
        modifier.wrapContentHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ////var createOrSignIn by remember { mutableStateOf(true) }
        ////Text("Login with:", style = MaterialTheme.typography.labelMedium)
        //Button(onClick = {
        //    actions.onGitHubSignIn()
        //}) {
        //    Text("GitHub sign in")
        //}
        Divider()
        Text("Or ${if (isRegisterFlow) "Sign up" else "Login"} with e-mail")
        //Row(verticalAlignment = Alignment.CenterVertically) {
        //    Text("Login")
        //    Switch(createOrSignIn, onCheckedChange = { createOrSignIn = it })
        //    Text("Create")
        //}
        val login = remember { mutableStateOf<String?>(null) }
        val password = remember { mutableStateOf<String?>(null) }
        val confirm = remember { mutableStateOf<String?>(null) }
        val loginError = remember { mutableStateOf<Error?>(null) }
        val passwordError = remember { mutableStateOf<Error?>(null) }
        val confirmationError = remember { mutableStateOf<Error?>(null) }
        if (isRegisterFlow) {
            EmailCreate(
                Modifier,
                loginState = login,
                passwordState = password,
                confirmState = confirm,
                loginValidationError = loginError,
                passwordValidationError = passwordError,
                confirmationValidationError = confirmationError
            )
        } else {
            EmailSignIn(
                Modifier,
                loginState = login,
                passwordState = password,
                loginValidationError = loginError,
                passwordValidationError = passwordError
            )
        }
        Column(Modifier.fillMaxWidth(0.5f), horizontalAlignment = Alignment.CenterHorizontally) {
            Button(onClick = {
                val loginValue = login.value?.trim()?.lowercase()
                val passwordValue = password.value
                loginError.value = null
                passwordError.value = null
                confirmationError.value = null
                if (isRegisterFlow) {
                    if (loginValue.isNullOrEmpty()) {
                        loginError.value = Error.Empty
                    } else if (!EmailValidator.matches(loginValue)) {
                        loginError.value = Error.RequirementsNotMet
                    }
                    if (passwordValue.isNullOrEmpty()) {
                        passwordError.value = Error.Empty
                    } else if (!actions.onValidatePassword(passwordValue)) {
                        passwordError.value = Error.RequirementsNotMet
                    }
                    if (passwordError.value != null || loginError.value != null || loginValue == null || passwordValue == null) {
                        return@Button
                    }
                    val confirmValue = confirm.value
                    if (passwordValue != confirmValue) {
                        passwordError.value = Error.Confirmation
                        confirmationError.value = Error.Confirmation
                        return@Button
                    }
                    actions.onEmailCreate(loginValue, passwordValue)
                } else {
                    if (loginValue.isNullOrEmpty()) {
                        loginError.value = Error.Empty
                    }
                    if (passwordValue.isNullOrEmpty()) {
                        passwordError.value = Error.Empty
                    }
                    if (loginError.value != null || passwordError.value != null || loginValue == null || passwordValue == null) {
                        return@Button
                    }
                    actions.onEmailSignIn(loginValue, passwordValue)
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text(if (isRegisterFlow) "Create account" else "Sign in")
            }
        }
    }
}

@Composable
private fun EmailTextField(
    value: String,
    error: Error?,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text("Login")
        },
        isError = error != null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        supportingText = if (error != null) {
            {
                val messageRes = when (error) {
                    Error.Empty -> R.string.empty_email_error
                    Error.RequirementsNotMet,
                    Error.Confirmation -> R.string.invalid_email_error
                }
                Text(
                    text = stringResource(messageRes),
                    color = MaterialTheme.colorScheme.error
                )
            }
        } else {
            null
        }
    )
}

@Composable
private fun PasswordTextField(
    value: String,
    label: String,
    error: Error?,
    isPasswordVisible: Boolean,
    onTogglePasswordVisibility: () -> Unit,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(label)
        },
        isError = error != null,
        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = onTogglePasswordVisibility) {
                Icon(
                    imageVector = if (isPasswordVisible) VisibilityOffIcon else VisibilityIcon,
                    contentDescription = if (isPasswordVisible) "Hide password" else "Show password"
                )
            }
        },
        supportingText = if (error != null) {
            {
                val messageRes = when (error) {
                    Error.Empty -> R.string.empty_password_error
                    Error.RequirementsNotMet -> R.string.invalid_password_error
                    Error.Confirmation -> R.string.passwords_do_not_match_error
                }
                Text(
                    text = stringResource(messageRes),
                    color = MaterialTheme.colorScheme.error
                )
            }
        } else {
            null
        }
    )
}

@Composable
fun EmailCreate(
    modifier: Modifier = Modifier,
    loginState: MutableState<String?>,
    passwordState: MutableState<String?>,
    confirmState: MutableState<String?>,
    loginValidationError: MutableState<Error?>,
    passwordValidationError: MutableState<Error?>,
    confirmationValidationError: MutableState<Error?>
) {
    var login by loginState
    var password by passwordState
    var confirm by confirmState
    var isPasswordVisible by remember { mutableStateOf(false) }
    val loginError by loginValidationError
    val passwordError by passwordValidationError
    val confirmationError by confirmationValidationError
    Column(modifier) {
        EmailTextField(
            value = login.orEmpty(),
            error = loginError,
            onValueChange = {
                login = it
            }
        )
        PasswordTextField(
            value = password.orEmpty(),
            label = "Password",
            error = passwordError,
            isPasswordVisible = isPasswordVisible,
            onTogglePasswordVisibility = { isPasswordVisible = !isPasswordVisible },
            onValueChange = {
                password = it
            }
        )
        PasswordTextField(
            value = confirm.orEmpty(),
            label = "Confirm password",
            error = confirmationError,
            isPasswordVisible = isPasswordVisible,
            onTogglePasswordVisibility = { isPasswordVisible = !isPasswordVisible },
            onValueChange = {
                confirm = it
            }
        )
    }
}

@Composable
fun EmailSignIn(
    modifier: Modifier = Modifier,
    loginState: MutableState<String?>,
    passwordState: MutableState<String?>,
    loginValidationError: MutableState<Error?>,
    passwordValidationError: MutableState<Error?>
) {
    var login by loginState
    var password by passwordState
    var isPasswordVisible by remember { mutableStateOf(false) }
    val loginError by loginValidationError
    val passwordError by passwordValidationError
    Column(modifier) {
        EmailTextField(
            value = login.orEmpty(),
            error = loginError,
            onValueChange = {
                login = it
            }
        )
        PasswordTextField(
            value = password.orEmpty(),
            label = "Password",
            error = passwordError,
            isPasswordVisible = isPasswordVisible,
            onTogglePasswordVisibility = { isPasswordVisible = !isPasswordVisible },
            onValueChange = {
                password = it
            }
        )
    }
}

@Preview(widthDp = 320, heightDp = 640)
@Composable
fun LoginPreview() {
    AppTheme {
        LoginScreen(Modifier.fillMaxSize(), ViewType.SourceSelection, false, object : LoginActions {
            override fun onGitHubSignIn() {
                TODO("Not yet implemented")
            }
            override fun onGitHubSignOut() {
                TODO("Not yet implemented")
            }

            override fun onGitHubLink() {
                TODO("Not yet implemented")
            }

            override fun onEmailCreate(login: String, password: String) {
                TODO("Not yet implemented")
            }

            override fun onEmailSignIn(login: String, password: String) {
                TODO("Not yet implemented")
            }

            override fun onDeleteAccount() {
                TODO("Not yet implemented")
            }

            override fun onValidatePassword(password: String): Boolean {
                TODO("Not yet implemented")
            }
        }, object: WelcomeActions {
            override fun onLogin() {
                TODO("Not yet implemented")
            }

            override fun onRegister() {
                TODO("Not yet implemented")
            }

            override fun onGuestSignIn() {
                TODO("Not yet implemented")
            }
        }, object : ImportActions {
            override fun importFromSource(source: Source) {
                TODO("Not yet implemented")
            }

            override fun cancelImport() {
                TODO("Not yet implemented")
            }
        })
    }
}