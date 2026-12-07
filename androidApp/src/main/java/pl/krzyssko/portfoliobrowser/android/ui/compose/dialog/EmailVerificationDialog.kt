package pl.krzyssko.portfoliobrowser.android.ui.compose.dialog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import pl.krzyssko.portfoliobrowser.R
import pl.krzyssko.portfoliobrowser.android.ui.theme.AppTheme
import pl.krzyssko.portfoliobrowser.store.OnboardingState

@Composable
fun EmailVerificationDialog(
    modifier: Modifier = Modifier,
    title: String,
    state: OnboardingState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit
) {
    val isEmailNotVerified = state is OnboardingState.AwaitingEmailVerification

    if (isEmailNotVerified) {
        Dialog({}) {
            Card(shape = MaterialTheme.shapes.medium) {
                Column(modifier
                    .fillMaxWidth()
                    .padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = title, style = MaterialTheme.typography.titleLarge)
                    Box(modifier = Modifier.padding(vertical = 64.dp)) {
                        Text(text = stringResource(R.string.verify_email_message))
                    }

                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomEnd) {
                        TextButton(onClick = {
                            onDismiss()
                        }) {
                            Text(text = "Cancel")
                        }

                        TextButton(onClick = {
                            onRetry()
                        }) {
                            Text(text = "Retry")
                        }
                    }
                }
            }
        }
    }
}

@Preview(heightDp = 240)
@Composable
fun EmailVerificationDialogPreview() {
    AppTheme {
        EmailVerificationDialog(
            title = "Verification needed",
            state = OnboardingState.AwaitingEmailVerification,
            onDismiss = { },
            onRetry = { }
        )
    }
}