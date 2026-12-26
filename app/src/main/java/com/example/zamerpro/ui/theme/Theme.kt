package com.example.zamerpro.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFBBF24),              // Ярко-желтый (цвет рулетки для главных кнопок и акцентов)
    onPrimary = Color(0xFF1A202C),            // Темный текст на желтых кнопках (высокий контраст)
    primaryContainer = Color(0xFF3E3316),     // Приглушенный янтарный для плашек и выделений
    onPrimaryContainer = Color(0xFFFDE68A),   // Светло-желтый текст внутри контейнера

    secondary = Color(0xFF94A3B8),            // Холодный серо-синий (вторичные элементы)
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF28334A),   // Цвет крыши дома (для чипов и активных вкладок)
    onSecondaryContainer = Color(0xFFE2E8F0),

    background = Color(0xFF141B29),           // Глубокий темно-синий фон экрана
    onBackground = Color(0xFFF8F6F0),         // Теплый молочно-белый текст (как стены дома)
    surface = Color(0xFF141B29),
    onSurface = Color(0xFFF8F6F0),

    surfaceVariant = Color(0xFF1E2738),       // Цвет подложки иконки (карточки комнат и домов)
    onSurfaceVariant = Color(0xFFA0AEC0),     // Вторичный текст (подписи, единицы измерения)
    surfaceContainer = Color(0xFF1E2738),
    surfaceContainerHigh = Color(0xFF28334A), // Приподнятые карточки и диалоги

    outline = Color(0xFF475569),              // Границы полей ввода OutlinedTextField
    outlineVariant = Color(0xFF2D3748),       // Тонкие разделители
    error = Color(0xFFF87171)
)



private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFF59E0B),              // Янтарно-желтый (как рулетка в темной теме, но чуть плотнее для белого фона)
    onPrimary = Color(0xFF141B29),            // Темно-синий текст на желтых кнопках (точно как в темной теме)
    primaryContainer = Color(0xFFFEF3C7),     // Мягкий светло-желтый для активных плашек
    onPrimaryContainer = Color(0xFF451A03),

    secondary = Color(0xFF1E2738),            // Фирменный темно-синий графит иконки (для чипов и вторичных акцентов)
    onSecondary = Color(0xFFF8F6F0),
    secondaryContainer = Color(0xFFE2E8F0),   // Холодный светло-серо-синий (светлая версия крыши дома)
    onSecondaryContainer = Color(0xFF1E2738),

    background = Color(0xFFF4F6F9),           // Светлый прохладный серо-голубой фон (перекликается с синей подложкой иконки)
    onBackground = Color(0xFF141B29),         // Глубокий темно-синий текст вместо черного
    surface = Color(0xFFF4F6F9),
    onSurface = Color(0xFF141B29),

    surfaceVariant = Color(0xFFE6EBF2),       // Светло-синий графит для второстепенных блоков
    onSurfaceVariant = Color(0xFF475569),     // Приглушенный серо-синий для подписей
    surfaceContainer = Color(0xFFFFFFFF),     // Чисто белые карточки поверх прохладного фона
    surfaceContainerHigh = Color(0xFFEDF2F7),

    outline = Color(0xFF94A3B8),              // Границы полей ввода
    outlineVariant = Color(0xFFCBD5E1),       // Тонкие разделители
    error = Color(0xFFDC2626)
)



@Composable
fun ZamerProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}