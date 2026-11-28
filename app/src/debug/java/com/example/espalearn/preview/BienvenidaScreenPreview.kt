package com.example.espalearn.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.espalearn.ui.screens.bienvenida.BienvenidaScreen
import com.example.espalearn.ui.theme.EspaLearn_turco_espaniolTheme

@Preview(name = "Bienvenida — inicial", showBackground = true)
@Composable
private fun BienvenidaPreview() {
    EspaLearn_turco_espaniolTheme {
        BienvenidaScreen(onEntrar = {})
    }
}
