package com.northfield.vibrorpm.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.vibrorpm.BuildConfig
import com.northfield.vibrorpm.R
import com.northfield.vibrorpm.data.billing.BillingPlanOffer
import com.northfield.vibrorpm.data.billing.BillingState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun PaywallModalSheet(
    billingState: BillingState,
    onSelectPlan: (String) -> Unit,
    onRestorePurchases: () -> Unit,
    onToggleDebugPreview: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.paywall_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.paywall_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PaywallFeaturesList()
            billingState.offers.forEach { offer ->
                PaywallPlanCard(offer = offer, onSelectPlan = onSelectPlan)
            }
            if (BuildConfig.DEBUG) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.label_debug_pro_preview),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = billingState.isDebugProPreview,
                        onCheckedChange = onToggleDebugPreview,
                        modifier = Modifier.testTag("switch_debug_pro_preview"),
                    )
                }
            }
            if (billingState.isPendingPurchase) {
                Text(
                    text = "Purchase pending Google Play confirmation — Pro unlocks once settled.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (!billingState.statusMessage.isNullOrBlank()) {
                Text(
                    text = billingState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            val uriHandler = LocalUriHandler.current
            TextButton(
                onClick = {
                    runCatching {
                        uriHandler.openUri("https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm")
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(text = "Privacy & Subscription Terms")
            }
            PaywallFooterActions(
                onRestorePurchases = onRestorePurchases,
                onDismiss = onDismiss,
            )
            Spacer(modifier = Modifier.heightIn(min = 8.dp))
        }
    }
}

@Composable
private fun PaywallFeaturesList() {
    listOf(
        R.string.paywall_feat_ai,
        R.string.paywall_feat_pdf,
        R.string.paywall_feat_fleet,
        R.string.paywall_feat_sync,
    ).forEach { featRes ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(featRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun PaywallPlanCard(
    offer: BillingPlanOffer,
    onSelectPlan: (String) -> Unit,
) {
    val titleRes = when (offer.productId) {
        BillingState.SKU_MONTHLY -> R.string.plan_monthly_title
        BillingState.SKU_YEARLY -> R.string.plan_yearly_title
        else -> R.string.plan_lifetime_title
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (offer.isHighlightedBestValue) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        ),
        border = if (offer.isHighlightedBestValue) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = offer.formattedPrice,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Button(
                onClick = { onSelectPlan(offer.productId) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_plan_${offer.productId}"),
            ) {
                Text(text = offer.formattedPrice)
            }
        }
    }
}

@Composable
private fun PaywallFooterActions(
    onRestorePurchases: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        OutlinedButton(
            onClick = onRestorePurchases,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_restore_purchases"),
        ) {
            Text(text = stringResource(R.string.btn_restore_purchases))
        }
        TextButton(
            onClick = onDismiss,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_close_paywall"),
        ) {
            Text(text = stringResource(R.string.btn_close))
        }
    }
}
