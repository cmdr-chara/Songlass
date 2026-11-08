package dev.cmdrchara.songlass.theme.liquidglass

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.theme.AppTheme

/**
 * Label stays visible when populated; Liquid inset form and Material filled field.
 * [secret] masks the value on screen and requests a password keyboard.
 */
@Composable
fun GlassFormField(value: String, onValueChange: (String) -> Unit, label: String, enabled: Boolean, material: Boolean, modifier: Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default, keyboardActions: KeyboardActions = KeyboardActions.Default,
    secret: Boolean = false) {
    val colors = AppTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val visualTransformation = remember(secret) {
        if (secret) PasswordVisualTransformation() else VisualTransformation.None
    }
    val fieldKeyboardOptions = if (secret) keyboardOptions.copy(keyboardType = KeyboardType.Password) else keyboardOptions
    val floating = focused || value.isNotEmpty()
    val reduceMotion = AppTheme.accessibility.reduceMotion
    val shape = RoundedCornerShape(if (material) 16.dp else 14.dp)
    val fill = colors.label.copy(alpha = 0.06f)
    val stroke = if (focused) colors.accent else Color.Transparent
    Column(modifier.fillMaxWidth().padding(vertical = 6.dp)
        .clip(shape)
        .background(fill)
        .border(if (focused) 2.dp else 1.dp, stroke, shape)
        .then(if (reduceMotion) Modifier else Modifier.animateContentSize())
        .padding(horizontal = 16.dp, vertical = if (floating) 8.dp else 14.dp)) {
        if (floating) {
            AppText(label, AppTheme.typography.caption1,
                color = if (focused) colors.accent else colors.secondaryLabel,
                modifier = Modifier.padding(bottom = 2.dp))
        }
        BasicTextField(value, onValueChange, Modifier.fillMaxWidth().semantics { contentDescription = label },
            enabled = enabled, singleLine = true, textStyle = AppTheme.typography.body.copy(color = colors.label),
            cursorBrush = SolidColor(colors.accent), interactionSource = interaction,
            keyboardOptions = fieldKeyboardOptions, keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            decorationBox = { inner ->
                Box {
                    if (!floating && value.isEmpty()) {
                        AppText(label, AppTheme.typography.body, color = colors.secondaryLabel)
                    }
                    inner()
                }
            })
    }
}
