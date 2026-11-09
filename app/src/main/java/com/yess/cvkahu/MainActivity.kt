package com.yess.cvkahu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yess.cvkahu.ui.components.KahuButton
import com.yess.cvkahu.ui.components.KahuCard
import com.yess.cvkahu.ui.components.KahuLogo
import com.yess.cvkahu.ui.components.KahuTextField
import com.yess.cvkahu.ui.theme.KahuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KahuTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Logo Circular de KAHÚ
                        KahuLogo(size = 120.dp)

                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            text = "Bienvenido a KAHÚ",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Centro Veterinario y Clínica",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                        )

                        Spacer(modifier = Modifier.height(32.dp))

                        // Tarjeta de prueba con componentes base
                        KahuCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Verificación del Sistema de Diseño",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(16.dp))

                                var testInput by remember { mutableStateOf("") }
                                KahuTextField(
                                    value = testInput,
                                    onValueChange = { testInput = it },
                                    label = "Correo o Usuario de prueba"
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                KahuButton(
                                    text = "Comenzar",
                                    onClick = { /* Acción de prueba */ }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
