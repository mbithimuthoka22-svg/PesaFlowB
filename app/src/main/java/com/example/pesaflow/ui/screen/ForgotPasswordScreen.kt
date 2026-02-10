package com.example.pesaflow.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.pesaflow.ui.viewmodel.UserViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordScreen(
    userViewModel: UserViewModel,
    onNavigateBack: () -> Unit
) {
    var recoveryMethod by remember { mutableStateOf<RecoveryMethod?>(null) }
    var email by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    val recoveryMessage by userViewModel.passwordRecoveryMessage.collectAsState()
    
    LaunchedEffect(recoveryMessage) {
        if (recoveryMessage != null) {
            if (recoveryMessage!!.contains("error", ignoreCase = true) || 
                recoveryMessage!!.contains("not found", ignoreCase = true)) {
                errorMessage = recoveryMessage
            } else {
                successMessage = recoveryMessage
            }
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Forgot Password") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Recover Your Password",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            
            Text(
                text = "Choose how you want to recover your password",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            when (recoveryMethod) {
                null -> {
                    // Recovery method selection
                    Button(
                        onClick = { recoveryMethod = RecoveryMethod.EMAIL },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Recover by Email")
                    }
                    
                    Button(
                        onClick = { recoveryMethod = RecoveryMethod.PHONE },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Recover by Phone Number")
                    }
                }
                
                RecoveryMethod.EMAIL -> {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        enabled = !isLoading
                    )
                    
                    if (newPassword.isNotBlank()) {
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            label = { Text("New Password") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !isLoading
                        )
                        
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text("Confirm Password") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !isLoading
                        )
                    }
                    
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    
                    if (successMessage != null) {
                        Text(
                            text = successMessage ?: "",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (newPassword.isBlank()) {
                            Button(
                                onClick = {
                                    if (email.isNotBlank()) {
                                        isLoading = true
                                        errorMessage = null
                                        successMessage = null
                                        userViewModel.recoverPasswordByEmail(
                                            email = email,
                                            onSuccess = {
                                                successMessage = it
                                                isLoading = false
                                            },
                                            onError = {
                                                errorMessage = it
                                                isLoading = false
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled = !isLoading && email.isNotBlank()
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text("Send Recovery Email")
                                }
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (newPassword == confirmPassword && newPassword.length >= 6) {
                                        isLoading = true
                                        errorMessage = null
                                        userViewModel.resetPassword(
                                            email = email,
                                            newPassword = newPassword,
                                            onSuccess = {
                                                successMessage = "Password reset successfully! You can now login."
                                                isLoading = false
                                            },
                                            onError = {
                                                errorMessage = it
                                                isLoading = false
                                            }
                                        )
                                    } else {
                                        errorMessage = if (newPassword != confirmPassword) {
                                            "Passwords do not match"
                                        } else {
                                            "Password must be at least 6 characters"
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled = !isLoading && newPassword.isNotBlank() && confirmPassword.isNotBlank()
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text("Reset Password")
                                }
                            }
                        }
                        
                        TextButton(
                            onClick = { 
                                recoveryMethod = null
                                email = ""
                                newPassword = ""
                                confirmPassword = ""
                                errorMessage = null
                                successMessage = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Back")
                        }
                    }
                }
                
                RecoveryMethod.PHONE -> {
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { phoneNumber = it },
                        label = { Text("Phone Number") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        enabled = !isLoading
                    )
                    
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    
                    if (successMessage != null) {
                        Text(
                            text = successMessage ?: "",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (phoneNumber.isNotBlank()) {
                                    isLoading = true
                                    errorMessage = null
                                    successMessage = null
                                    userViewModel.recoverPasswordByPhone(
                                        phoneNumber = phoneNumber,
                                        onSuccess = {
                                            successMessage = it
                                            isLoading = false
                                        },
                                        onError = {
                                            errorMessage = it
                                            isLoading = false
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                            enabled = !isLoading && phoneNumber.isNotBlank()
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text("Send Recovery SMS")
                            }
                        }
                        
                        TextButton(
                            onClick = { 
                                recoveryMethod = null
                                phoneNumber = ""
                                errorMessage = null
                                successMessage = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Back")
                        }
                    }
                }
            }
        }
    }
}

private enum class RecoveryMethod {
    EMAIL,
    PHONE
}

