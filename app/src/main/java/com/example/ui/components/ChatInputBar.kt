package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.HairlineCrimson
import com.example.ui.theme.ObsidianHeader
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun ChatInputBar(
    value: String,
    isGenerating: Boolean,
    languageShortLabel: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onVoiceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canSend = value.isNotBlank() && !isGenerating

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ObsidianHeader.copy(alpha = 0.96f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            HorizontalDivider(thickness = 1.dp, color = HairlineCrimson)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, PanelBorder)
                ) {
                    TextField(
                        value = value,
                        onValueChange = onValueChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.input_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextMuted
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("message_input"),
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (canSend) onSend()
                            }
                        ),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = CrimsonPrimary
                        )
                    )
                }

                Box(contentAlignment = Alignment.BottomCenter) {
                    IconButton(
                        onClick = onVoiceClick,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = ObsidianSurfaceHigh,
                            contentColor = TextPrimary
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("voice_input_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "${stringResource(R.string.action_mic)} ($languageShortLabel)",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                IconButton(
                    onClick = if (isGenerating) onStop else onSend,
                    enabled = isGenerating || value.isNotBlank(),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = CrimsonPrimary,
                        contentColor = TextPrimary,
                        disabledContainerColor = ObsidianSurfaceHigh,
                        disabledContentColor = TextMuted
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(if (isGenerating) "stop_button" else "send_button")
                ) {
                    Icon(
                        imageVector = if (isGenerating) {
                            Icons.Rounded.Stop
                        } else {
                            Icons.AutoMirrored.Rounded.Send
                        },
                        contentDescription = if (isGenerating) {
                            stringResource(R.string.action_stop_generation)
                        } else {
                            stringResource(R.string.action_send)
                        },
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}
