package com.example.hotelgo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.hotelgo.client.ClientActivity
import com.example.hotelgo.data.AuthRepository
import com.example.hotelgo.ui.theme.HotelGoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HotelGoTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    RoleSelector(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun RoleSelector(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Selecciona un Rol para probar")
        
        Spacer(modifier = Modifier.height(32.dp))

        Button(onClick = { 
            context.startActivity(Intent(context, ClientActivity::class.java)) 
        }) {
            Text(text = "Ir a Cliente")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(onClick = { 
            RoleLoginActivity.open(context, AuthRepository.ROLE_DRIVER)
        }) {
            Text(text = "Ir a Taxista")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(onClick = { 
            RoleLoginActivity.open(context, AuthRepository.ROLE_SUPERADMIN)
        }) {
            Text(text = "Ir a Superadmin")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(onClick = { 
            RoleLoginActivity.open(context, AuthRepository.ROLE_ADMIN)
        }) {
            Text(text = "Ir a Admin")
        }
    }
}