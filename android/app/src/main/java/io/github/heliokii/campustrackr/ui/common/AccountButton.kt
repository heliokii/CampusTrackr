package io.github.heliokii.campustrackr.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR
import io.github.heliokii.campustrackr.theme.Gutter
import io.github.heliokii.campustrackr.theme.LocalAppColors

/** Header action: Sign in when signed out; Account when signed in. */
@Composable
fun AccountButton(
    signedIn: Boolean,
    onSignIn: () -> Unit,
    onAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalAppColors.current
    Box(modifier = modifier.padding(end = if (signedIn) 8.dp else Gutter)) {
        if (signedIn) {
            IconButton(
                onClick = onAccount,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    painter = painterResource(LucideR.drawable.lucide_ic_circle_user_round),
                    contentDescription = "Account",
                    tint = c.ink,
                    modifier = Modifier.size(24.dp),
                )
            }
        } else {
            SecondaryButton(
                onPressed = onSignIn,
                fillWidth = false,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text("Sign in")
            }
        }
    }
}
