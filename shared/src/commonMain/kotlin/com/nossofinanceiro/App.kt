package com.nossofinanceiro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nossofinanceiro.data.AuthRepository
import com.nossofinanceiro.data.FinanceRepository
import com.nossofinanceiro.data.FinanceTransaction
import kotlinx.coroutines.launch

private val Forest = Color(0xFF176B4D)
private val Ink = Color(0xFF17251F)
private val Muted = Color(0xFF718078)
private val Canvas = Color(0xFFF5F8F6)

private enum class AuthScreen { LOGIN, SIGN_UP, RECOVERY }

@Composable
fun App() {
    MaterialTheme(colorScheme = lightColorScheme(
        primary = Forest,
        onPrimary = Color.White,
        background = Canvas,
        surface = Color.White,
        onSurface = Ink
    )) {
        AuthRoot()
    }
}

@Composable
private fun AuthRoot() {
    val repository = remember { AuthRepository() }
    val scope = rememberCoroutineScope()
    var screen by remember { mutableStateOf(AuthScreen.LOGIN) }
    var authenticated by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { authenticated = repository.hasSession() }
    if (authenticated) {
        FinanceDashboard(email = repository.currentEmail(), onSignOut = {
            scope.launch { repository.signOut(); authenticated = false; screen = AuthScreen.LOGIN }
        })
        return
    }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }

    fun runAuth(action: suspend () -> Unit, success: String, onSuccess: () -> Unit = {}) {
        scope.launch {
            busy = true
            message = null
            error = false
            try {
                action()
                message = success
                onSuccess()
            } catch (exception: Throwable) {
                error = true
                message = exception.message ?: "Não foi possível concluir. Tente novamente."
            } finally {
                busy = false
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Canvas) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(68.dp).background(Forest, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("R$", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
            Text("Nosso Financeiro", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text("Sua vida financeira, mais simples.", fontSize = 14.sp, color = Muted)
            Spacer(Modifier.height(28.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = Color.White,
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        when (screen) {
                            AuthScreen.LOGIN -> "Bem-vinda de volta"
                            AuthScreen.SIGN_UP -> "Crie sua conta"
                            AuthScreen.RECOVERY -> "Recuperar senha"
                        },
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Text(
                        when (screen) {
                            AuthScreen.LOGIN -> "Entre para acompanhar suas finanças."
                            AuthScreen.SIGN_UP -> "Comece seu espaço financeiro pessoal."
                            AuthScreen.RECOVERY -> "Enviaremos um link para redefinir sua senha."
                        },
                        color = Muted,
                        fontSize = 13.sp
                    )


                    if (screen == AuthScreen.SIGN_UP) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it; message = null },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Como podemos chamar você?") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; message = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("E-mail") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp)
                    )

                    if (screen != AuthScreen.RECOVERY) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; message = null },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Senha") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    if (screen == AuthScreen.LOGIN) {
                        TextButton(
                            onClick = { screen = AuthScreen.RECOVERY; message = null },
                            modifier = Modifier.align(Alignment.End)
                        ) { Text("Esqueci minha senha", color = Forest) }
                    }

                    Button(
                        onClick = {
                            when (screen) {
                                AuthScreen.LOGIN -> runAuth({ repository.signIn(email, password) }, "Login realizado.") { authenticated = true }
                                AuthScreen.SIGN_UP -> runAuth({ repository.signUp(name, email, password) }, "Cadastro enviado! Confira seu e-mail para confirmar a conta.")
                                AuthScreen.RECOVERY -> runAuth({ repository.sendPasswordRecovery(email) }, "Se o e-mail estiver cadastrado, você receberá as instruções de recuperação.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        enabled = !busy && email.contains("@") && (screen == AuthScreen.RECOVERY || password.length >= 6) && (screen != AuthScreen.SIGN_UP || name.trim().length >= 2),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Forest)
                    ) {
                        if (busy) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        else Text(
                            when (screen) {
                                AuthScreen.LOGIN -> "Entrar"
                                AuthScreen.SIGN_UP -> "Criar minha conta"
                                AuthScreen.RECOVERY -> "Enviar recuperação"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (screen != AuthScreen.RECOVERY) {
                        Text(
                            "ou",
                            modifier = Modifier.fillMaxWidth(),
                            color = Muted,
                            fontSize = 12.sp
                        )
                        TextButton(
                            onClick = {
                                runAuth(
                                    { repository.signInWithGoogle() },
                                    "Abrindo o Google para continuar..."
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !busy
                        ) {
                            Text(
                                "G  Continuar com Google",
                                color = Ink,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (message != null) {
                        Text(message!!, color = if (error) Color(0xFFB3261E) else Forest, fontSize = 13.sp)
                    }

                    TextButton(
                        onClick = {
                            screen = when (screen) {
                                AuthScreen.LOGIN -> AuthScreen.SIGN_UP
                                AuthScreen.SIGN_UP, AuthScreen.RECOVERY -> AuthScreen.LOGIN
                            }
                            message = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            when (screen) {
                                AuthScreen.LOGIN -> "Não tem uma conta? Criar conta"
                                AuthScreen.SIGN_UP, AuthScreen.RECOVERY -> "Voltar para entrar"
                            },
                            color = Forest,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("Seus dados financeiros são protegidos por acesso individual.", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun FinanceDashboard(email: String, onSignOut: () -> Unit) {
    val repository = remember { FinanceRepository() }
    val scope = rememberCoroutineScope()
    var transactions by remember { mutableStateOf<List<FinanceTransaction>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var showForm by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("expense") }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            loading = true
            try { transactions = repository.recentTransactions(); message = null }
            catch (e: Throwable) { message = e.message ?: "Não foi possível carregar seus lançamentos." }
            finally { loading = false }
        }
    }
    LaunchedEffect(Unit) { refresh() }

    val income = transactions.filter { it.kind == "income" }.sumOf { it.amountMinor }
    val expenses = transactions.filter { it.kind == "expense" }.sumOf { it.amountMinor }
    val balance = income - expenses
    fun money(value: Long): String {
        val abs = kotlin.math.abs(value)
        return (if (value < 0) "-R$ " else "R$ ") + (abs / 100).toString() + "," + (abs % 100).toString().padStart(2, '0')
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Canvas) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("Nosso Financeiro", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("Olá! Vamos cuidar do seu dinheiro.", fontSize = 12.sp, color = Muted)
                }
                TextButton(onClick = onSignOut) { Text("Sair", color = Forest) }
            }
            Surface(shape = RoundedCornerShape(22.dp), color = Forest, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SALDO DO PERÍODO", color = Color.White.copy(alpha = .78f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (loading) "Carregando..." else money(balance), color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Column {
                            Text("Receitas", color = Color.White.copy(alpha = .75f), fontSize = 11.sp)
                            Text(money(income), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Column {
                            Text("Despesas", color = Color.White.copy(alpha = .75f), fontSize = 11.sp)
                            Text(money(expenses), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { kind = "income"; showForm = true; message = null }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Forest)) { Text("+ Receita") }
                Button(onClick = { kind = "expense"; showForm = true; message = null }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB65A4A))) { Text("+ Despesa") }
            }
            if (showForm) {
                Surface(shape = RoundedCornerShape(18.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (kind == "income") "Nova receita" else "Nova despesa", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Valor (R$)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { showForm = false }) { Text("Cancelar", color = Muted) }
                            Button(
                                enabled = !busy && description.isNotBlank() && amount.replace(",", ".").toDoubleOrNull()?.let { it > 0 } == true,
                                onClick = {
                                    val cents = ((amount.replace(",", ".").toDoubleOrNull() ?: 0.0) * 100).toLong()
                                    scope.launch {
                                        busy = true
                                        try {
                                            repository.addTransaction(description, cents, kind)
                                            description = ""; amount = ""; showForm = false
                                            refresh()
                                        } catch (e: Throwable) { message = e.message ?: "Não foi possível salvar." }
                                        finally { busy = false }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Forest)
                            ) { Text(if (busy) "Salvando..." else "Salvar") }
                        }
                    }
                }
            }
            if (message != null) Text(message!!, color = Color(0xFFB3261E), fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Últimos lançamentos", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                TextButton(onClick = { refresh() }) { Text("Atualizar", color = Forest) }
            }
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Forest) }
            } else if (transactions.isEmpty()) {
                Surface(shape = RoundedCornerShape(18.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Seu espaço está pronto!", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text("Você ainda não tem lançamentos. Adicione sua primeira receita ou despesa acima.", fontSize = 12.sp, color = Muted)
                    }
                }
            } else {
                transactions.forEach { item ->
                    Surface(shape = RoundedCornerShape(15.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(item.description, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(if (item.kind == "income") "Receita" else "Despesa", color = Muted, fontSize = 11.sp)
                            }
                            Text((if (item.kind == "income") "+" else "-") + money(item.amountMinor), color = if (item.kind == "income") Forest else Color(0xFFB65A4A), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text("Dados protegidos no seu espaço • $email", color = Muted, fontSize = 10.sp)
        }
    }
}
