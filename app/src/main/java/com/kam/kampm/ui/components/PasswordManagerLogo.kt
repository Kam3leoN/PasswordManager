package com.kam.kampm.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.kam.kampm.R

/**
 * Vector brand mark tinted with the active Material color so Dynamic Color
 * (Material You) recolors the logo with the current scheme.
 */
@Composable
fun PasswordManagerLogo(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Icon(
        painter = painterResource(R.drawable.ic_passwordmanager_logo),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint
    )
}
