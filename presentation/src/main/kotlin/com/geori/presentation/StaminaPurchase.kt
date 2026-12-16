package com.geori.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class StaminaPurchaseState(
    val owned: Boolean = false,
    val pending: Boolean = false,
    val price: String? = null,
    val message: Message? = null,
) {
    enum class Message { CHECKING, RESTORED, NOT_OWNED, PENDING, UNAVAILABLE }
}

internal data class StaminaPurchaseActions(
    val state: StaminaPurchaseState,
    val buy: () -> Unit,
    val restore: () -> Unit,
)

internal val LocalStaminaPurchase = staticCompositionLocalOf<StaminaPurchaseActions?> { null }

@Composable
internal fun StaminaPurchaseCard(actions: StaminaPurchaseActions) {
    val state = actions.state
    OutlinedCard(Modifier.fillMaxWidth().testTag("stamina-purchase")) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.unlimited_stamina), fontWeight = FontWeight.Bold)
            Text(stringResource(if (state.owned) R.string.stamina_owned else R.string.stamina_purchase_description))
            if (!state.owned && !state.pending) state.price?.let { price ->
                Button(onClick = actions.buy, modifier = Modifier.fillMaxWidth().testTag("buy-stamina")) {
                    Text(stringResource(R.string.stamina_buy, price))
                }
            }
            TextButton(
                onClick = actions.restore,
                enabled = state.message != StaminaPurchaseState.Message.CHECKING,
                modifier = Modifier.testTag("restore-stamina"),
            ) { Text(stringResource(R.string.stamina_restore)) }
            state.message?.let {
                Text(stringResource(when (it) {
                    StaminaPurchaseState.Message.CHECKING -> R.string.stamina_checking
                    StaminaPurchaseState.Message.RESTORED -> R.string.stamina_restored
                    StaminaPurchaseState.Message.NOT_OWNED -> R.string.stamina_not_owned
                    StaminaPurchaseState.Message.PENDING -> R.string.stamina_pending
                    StaminaPurchaseState.Message.UNAVAILABLE -> R.string.stamina_play_unavailable
                }), modifier = Modifier.testTag("stamina-purchase-status"))
            }
        }
    }
}
