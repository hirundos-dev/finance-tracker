package com.example.marle.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.marle.core.ui.R
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.AppIcon24
import com.example.marle.core.ui.components.Button
import com.example.marle.core.ui.components.ButtonSize
import com.example.marle.core.ui.components.ButtonVariant
import com.example.marle.core.ui.R as CoreUiR

enum class ModalCardScrimStyle {
    Light,
    Strong
}

enum class ModalCardActionType {
    PRIMARY,
    SECONDARY
}

data class ModalCardAction(
    val text: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val loading: Boolean = false,
    val type: ModalCardActionType = ModalCardActionType.PRIMARY,
    val icon: ImageVector? = null
)

private val CardMaxWidth = 448.dp
private val CardHorizontalMargin = Spacing.md
private val CardBottomMargin = Spacing.lg
private val HeaderZoneHeight = 64.dp
private val HeroSize = 120.dp

@Composable
fun ModalCard(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String,
    primaryAction: ModalCardAction,
    modifier: Modifier = Modifier,
    description: String? = null,
    secondaryAction: ModalCardAction? = null,
    heroImage: @Composable (() -> Unit)? = null,
    extraContent: @Composable (() -> Unit)? = null,
    scrimStyle: ModalCardScrimStyle = ModalCardScrimStyle.Strong,
    dismissOnScrim: Boolean = true,
    dismissOnBack: Boolean = true,
    enableSwipeDismiss: Boolean = false
) {
    if (!visible) return

    Dialog(
        onDismissRequest = { if (dismissOnBack) onDismiss() },
        properties = DialogProperties(
            dismissOnClickOutside = dismissOnScrim,
            dismissOnBackPress = dismissOnBack,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (scrimStyle == ModalCardScrimStyle.Strong) {
                        Color.Black.copy(alpha = 0.2f)
                    } else {
                        Color.Black.copy(alpha = 0.1f)
                    }
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = dismissOnScrim
                ) { onDismiss() }
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter
            ) {
                val cardWidth = (maxWidth - CardHorizontalMargin * 2).coerceAtMost(CardMaxWidth)

                var contentShown by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { contentShown = true }

                AnimatedVisibility(
                    visible = contentShown,
                    enter = slideInVertically(
                        initialOffsetY = { it / 4 },
                        animationSpec = tween(240)
                    ) + fadeIn(animationSpec = tween(200)),
                    modifier = modifier
                        .align(Alignment.BottomCenter)
                        .width(cardWidth)
                        .padding(bottom = CardBottomMargin)
                        .navigationBarsPadding()
                ) {
                    ModalCardBody(
                        title = title,
                        description = description,
                        heroImage = heroImage,
                        extraContent = extraContent,
                        primaryAction = primaryAction,
                        secondaryAction = secondaryAction,
                        onDismiss = onDismiss,
                        enableSwipeDismiss = enableSwipeDismiss,
                        cardWidth = cardWidth,
                        horizontalMargin = CardHorizontalMargin
                    )
                }
            }
        }
    }
}

@Composable
private fun ModalCardBody(
    title: String,
    description: String?,
    heroImage: (@Composable (() -> Unit))?,
    extraContent: (@Composable (() -> Unit))?,
    primaryAction: ModalCardAction,
    secondaryAction: ModalCardAction?,
    onDismiss: () -> Unit,
    enableSwipeDismiss: Boolean,
    cardWidth: Dp,
    horizontalMargin: Dp
) {
    val contentWidth = cardWidth - horizontalMargin * 2
    val closeContentDescription = stringResource(CoreUiR.string.close)

    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val bodyModifier = if (enableSwipeDismiss) {
        Modifier.swipeDownToDismiss(currentOnDismiss)
    } else {
        Modifier
    }

    Column(
        modifier = bodyModifier
            .clip(RoundedCornerShape(Radius.xl))
            .background(FinanceTheme.colors.backgroundElevated01)
            // Тапы по карточке поглощаются без экспонирования «кликабельности» в a11y:
            // пустой clickable {} объявлял карточку кнопкой без действия. Так же не даём
            // тапу «просочиться» на кликабельный фон (скрим) и закрыть модалку.
            .pointerInput(Unit) { detectTapGestures { } },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HeaderZoneHeight),
            contentAlignment = Alignment.TopEnd
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .padding(top = Spacing.sm, end = Spacing.xs)
                    .size(48.dp)
                    .semantics { contentDescription = closeContentDescription }
            ) {
                AppIcon24(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = FinanceTheme.colors.textMuted
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = contentWidth)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            if (heroImage != null) {
                Box(modifier = Modifier.size(HeroSize)) {
                    heroImage()
                }
                Spacer(modifier = Modifier.height(Spacing.lg))
            }

            Text(
                text = title,
                style = FinanceTypography.h3,
                color = FinanceTheme.colors.textDefault,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (description != null) {

                Text(
                    text = description,
                    style = FinanceTypography.body2,
                    color = FinanceTheme.colors.textSoft,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (extraContent != null) {
                Spacer(modifier = Modifier.height(Spacing.md))
                extraContent()
            }

            Spacer(modifier = Modifier.height(Spacing.lg))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = horizontalMargin, end = horizontalMargin, top = Spacing.sm, bottom = Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            ActionButton(action = primaryAction, contentWidth = contentWidth)
            if (secondaryAction != null) {
                ActionButton(action = secondaryAction, contentWidth = contentWidth)
            }
        }
    }
}

@Composable
private fun ActionButton(
    action: ModalCardAction,
    contentWidth: Dp
) {
    Button(
        onClick = action.onClick,
        size = ButtonSize.M,
        variant = if (action.type == ModalCardActionType.PRIMARY) {
            ButtonVariant.PRIMARY
        } else {
            ButtonVariant.SECONDARY
        },
        enabled = action.enabled,
        isLoading = action.loading,
        icon = action.icon?.let { icon ->
            {
                AppIcon24(imageVector = icon, contentDescription = null)
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = contentWidth)
    ) {
        Text(action.text)
    }
}

private fun Modifier.swipeDownToDismiss(onDismiss: () -> Unit): Modifier {
    var accumulated = 0f
    return this.pointerInput(Unit) {
        detectVerticalDragGestures(
            onDragEnd = {
                if (accumulated > 100.dp.toPx()) onDismiss()
                accumulated = 0f
            }
        ) { _, dragAmount ->
            accumulated += dragAmount
        }
    }
}

@Preview
@Composable
private fun ModalCardPreview() {
    MarleTheme {
        ModalCard(
            visible = true,
            onDismiss = {},
            title = "Удалить транзакцию?",
            description = "Действие нельзя отменить.",
            primaryAction = ModalCardAction(
                text = "Удалить",
                onClick = {}
            ),
            secondaryAction = ModalCardAction(
                text = "Отмена",
                onClick = {},
                type = ModalCardActionType.SECONDARY
            )
        )
    }
}