package io.legado.app.ui.widget.components.privacy

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.text.AppText
import ui.feice.mochi.basic.MochiCodeField
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.shape.MochiRoundedRectangle

/** 私密密码输入：Mochi 下用库输入框，其它引擎保持原有下划线输入框。 */
@Composable
fun PrivatePasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Password,
    numeric: Boolean = false,
    showNumericKeypad: Boolean = false,
) {
    if (numeric) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                MochiCodeField(
                    value = value,
                    onValueChange = { onValueChange(it.filter(Char::isDigit).take(6)) },
                    modifier = modifier.fillMaxWidth(),
                    length = 6,
                )
            } else {
                AppTextField(
                    value = value,
                    onValueChange = { onValueChange(it.filter(Char::isDigit).take(6)) },
                    label = label,
                    backgroundColor = LegadoTheme.colorScheme.surface,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = modifier.fillMaxWidth(),
                )
            }
            if (showNumericKeypad) {
                NumericPasswordKeypad(
                    onDigit = {
                        if (value.length < 6) onValueChange(value + it)
                    },
                    onBackspace = { onValueChange(value.dropLast(1)) },
                )
            }
        }
        return
    }
    if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
        MochiTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier.fillMaxWidth(),
            placeholder = label,
            singleLine = true,
            secure = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        )
    } else {
        AppTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            backgroundColor = LegadoTheme.colorScheme.surface,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = modifier.fillMaxWidth(),
        )
    }
}

/** 数字密码的 3×4 键盘：与 Mochi 卡片同圆角，验证时无需拉起系统键盘。 */
@Composable
private fun NumericPasswordKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
) {
    val keyShape = MochiRoundedRectangle(18.dp)
    val surface = LegadoTheme.colorScheme.surfaceContainerHigh
    val keys = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "⌫"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        keys.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(keyShape)
                            .background(surface)
                            .then(
                                if (key.isEmpty()) Modifier
                                else Modifier.clickable {
                                    when (key) {
                                        "⌫" -> onBackspace()
                                        else -> onDigit(key)
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (key.isNotEmpty()) {
                            AppText(
                                text = key,
                                color = LegadoTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
