package io.github.heliokii.campustrackr.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import io.github.heliokii.campustrackr.theme.AppType
import io.github.heliokii.campustrackr.theme.LocalAppColors
import io.github.heliokii.campustrackr.ui.common.AppScaffold
import io.github.heliokii.campustrackr.ui.common.PrimaryButton
import io.github.heliokii.campustrackr.ui.signature.Ticket

/** Unknown links land here, and reports that no longer exist. */
@Composable
fun NotFoundScreen(
    onBackToBrowse: () -> Unit,
    canPop: Boolean = false,
    onPop: (() -> Unit)? = null,
    onHome: (() -> Unit)? = null,
    title: String = "This page went missing",
    lead: String = "The link may be old or mistyped.",
) {
    val c = LocalAppColors.current
    AppScaffold(
        title = title,
        canPop = canPop,
        onPop = onPop,
        onHome = onHome,
        kicker = {
            Ticket(
                mark = { Text("?") },
                label = "Error 404",
            )
        },
    ) {
        Text(lead, style = AppType.lead.copy(color = c.ink))
        Box(contentAlignment = Alignment.CenterStart) {
            PrimaryButton(label = "Back to browse", onPressed = onBackToBrowse)
        }
    }
}
