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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.nossofinanceiro.data.FinanceAiRepository
import com.nossofinanceiro.data.AiTransactionSuggestion
import kotlinx.coroutines.launch
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes

private val Forest = Color(0xFF176B4D)
private val Ink = Color(0xFF17251F)
private val Muted = Color(0xFF718078)
private val Canvas = Color(0xFFF5F8F6)

private enum class AuthScreen { LOGIN, SIGN_UP, RECOVERY }

private data class PendingAttachment(val name: String, val mimeType: String, val bytes: ByteArray)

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

private enum class FinanceTab { HOME, REPORTS, ACCOUNTS, CARDS, RECURRING, DEBTS }

@Composable
private fun FinanceDashboard(email: String, onSignOut: () -> Unit) {
    val repository = remember { FinanceRepository() }
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(FinanceTab.HOME) }
    var accountMenuExpanded by remember { mutableStateOf(false) }
    var transactions by remember { mutableStateOf<List<FinanceTransaction>>(emptyList()) }
    var accounts by remember { mutableStateOf<List<com.nossofinanceiro.data.FinanceAccount>>(emptyList()) }
    var cards by remember { mutableStateOf<List<com.nossofinanceiro.data.FinanceCard>>(emptyList()) }
    var recurring by remember { mutableStateOf<List<com.nossofinanceiro.data.RecurringExpense>>(emptyList()) }
    var debts by remember { mutableStateOf<List<com.nossofinanceiro.data.FinanceDebt>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("expense") }
    var fieldA by remember { mutableStateOf("") }
    var fieldB by remember { mutableStateOf("") }
    var fieldC by remember { mutableStateOf("") }
    var fieldD by remember { mutableStateOf("") }
    var reportMonth by remember { mutableStateOf("2026-12") }
    var transactionInstallments by remember { mutableStateOf("1") }
    var pendingAttachments by remember { mutableStateOf<List<PendingAttachment>>(emptyList()) }
    val aiRepository = remember { FinanceAiRepository() }
    var aiSuggestions by remember { mutableStateOf<List<AiTransactionSuggestion>>(emptyList()) }
    var aiSummary by remember { mutableStateOf<String?>(null) }
    var aiWarnings by remember { mutableStateOf<List<String>>(emptyList()) }
    var analyzingAttachment by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberFilePickerLauncher(type = FileKitType.Image, onError = { message = it.message }) { file ->
        if (file != null) scope.launch {
            try {
                val bytes = file.readBytes()
                if (bytes.size > 15 * 1024 * 1024) message = "A foto deve ter até 15 MB."
                else pendingAttachments = pendingAttachments + PendingAttachment(file.name, when(file.name.substringAfterLast('.', "").lowercase()) { "png" -> "image/png"; "webp" -> "image/webp"; "heic" -> "image/heic"; else -> "image/jpeg" }, bytes)
            } catch (e: Throwable) { message = e.message ?: "Não foi possível ler a foto." }
        }
    }
    val audioPicker = rememberFilePickerLauncher(type = FileKitType.File(extensions = listOf("m4a", "mp3", "wav", "webm")), onError = { message = it.message }) { file ->
        if (file != null) scope.launch {
            try {
                val bytes = file.readBytes()
                if (bytes.size > 15 * 1024 * 1024) message = "O áudio deve ter até 15 MB."
                else pendingAttachments = pendingAttachments + PendingAttachment(file.name, when(file.name.substringAfterLast('.', "").lowercase()) { "mp3" -> "audio/mpeg"; "wav" -> "audio/wav"; "webm" -> "audio/webm"; else -> "audio/mp4" }, bytes)
            } catch (e: Throwable) { message = e.message ?: "Não foi possível ler o áudio." }
        }
    }

    val pdfPicker = rememberFilePickerLauncher(type = FileKitType.File(extensions = listOf("pdf")), onError = { message = it.message }) { file ->
        if (file != null) scope.launch {
            try {
                val bytes = file.readBytes()
                if (bytes.size > 15 * 1024 * 1024) message = "O PDF deve ter até 15 MB."
                else pendingAttachments = pendingAttachments + PendingAttachment(file.name, "application/pdf", bytes)
            } catch (e: Throwable) { message = e.message ?: "Não foi possível ler o PDF." }
        }
    }
    fun analyzeAttachment(attachment: PendingAttachment) {
        scope.launch { analyzingAttachment = attachment.name; message = null; try {
            val analysis = aiRepository.analyzeAttachment(attachment.name, attachment.mimeType, attachment.bytes)
            aiSummary = analysis.summary; aiWarnings = analysis.warnings; aiSuggestions = aiSuggestions + analysis.transactions
            if (analysis.transactions.isEmpty()) message = "A IA leu o arquivo, mas não encontrou movimentações seguras para sugerir."
        } catch (e: Throwable) { message = e.message ?: "Não foi possível analisar o anexo." } finally { analyzingAttachment = null } }
    }

    fun cents(value: String): Long = ((value.replace(",", ".").toDoubleOrNull() ?: 0.0) * 100).toLong()
    fun refresh() {
        scope.launch {
            loading = true
            try {
                transactions = repository.recentTransactions()
                accounts = repository.accounts()
                cards = repository.cards()
                recurring = repository.recurringExpenses()
                debts = repository.debts()
                message = null
            } catch (e: Throwable) { message = e.message ?: "Não foi possível carregar seus dados." }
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
    fun resetForm() { showForm = false; aiSuggestions = emptyList(); aiSummary = null; aiWarnings = emptyList(); fieldA = ""; fieldB = ""; fieldC = ""; fieldD = ""; description = ""; amount = ""; pendingAttachments = emptyList() }

    Surface(modifier = Modifier.fillMaxSize(), color = Canvas) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("Nosso Financeiro", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("Seu controle financeiro em um só lugar", fontSize = 11.sp, color = Muted)
                }
                Box {
                    TextButton(onClick = { accountMenuExpanded = true }) { Text("Conta ▾", color = Forest, fontWeight = FontWeight.SemiBold) }
                    DropdownMenu(expanded = accountMenuExpanded, onDismissRequest = { accountMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Trocar de conta") }, onClick = { accountMenuExpanded = false; onSignOut() })
                        DropdownMenuItem(text = { Text("Desconectar esta conta") }, onClick = { accountMenuExpanded = false; onSignOut() })
                    }
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(FinanceTab.HOME, FinanceTab.REPORTS, FinanceTab.ACCOUNTS, FinanceTab.CARDS, FinanceTab.RECURRING, FinanceTab.DEBTS).forEach { item ->
                    val label = when(item) { FinanceTab.HOME -> "Início"; FinanceTab.REPORTS -> "Relatórios"; FinanceTab.ACCOUNTS -> "Contas"; FinanceTab.CARDS -> "Cartões"; FinanceTab.RECURRING -> "Fixas"; FinanceTab.DEBTS -> "Dívidas" }
                    TextButton(onClick = { tab = item; showForm = false; message = null }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                        Text(label, color = if(tab == item) Forest else Muted, fontSize = 10.sp, fontWeight = if(tab == item) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            if (message != null) Text(message!!, color = Color(0xFFB3261E), fontSize = 12.sp)
            when(tab) {
                FinanceTab.HOME -> {
                    Surface(shape = RoundedCornerShape(20.dp), color = Forest, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("SALDO REGISTRADO", color = Color.White.copy(alpha=.78f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Text(if(loading) "Carregando..." else money(balance), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                Column { Text("Receitas", color=Color.White.copy(alpha=.75f),fontSize=11.sp); Text(money(income),color=Color.White,fontWeight=FontWeight.SemiBold) }
                                Column { Text("Despesas", color=Color.White.copy(alpha=.75f),fontSize=11.sp); Text(money(expenses),color=Color.White,fontWeight=FontWeight.SemiBold) }
                            }
                        }
                    }
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()) {
                        Button(onClick={kind="income";showForm=true},modifier=Modifier.weight(1f),colors=ButtonDefaults.buttonColors(containerColor=Forest)){Text("+ Receita")}
                        Button(onClick={kind="expense";showForm=true},modifier=Modifier.weight(1f),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFB65A4A))){Text("+ Despesa")}
                    }
                    if(showForm) {
                        Surface(shape=RoundedCornerShape(22.dp),color=Color(0xFFEAF3EE),modifier=Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                                Text("Novo registro",fontSize=17.sp,fontWeight=FontWeight.Bold,color=Ink)
                                Surface(shape=RoundedCornerShape(16.dp),color=Color.White,modifier=Modifier.align(Alignment.Start)) {
                                    Text(if(kind=="income") "Vamos registrar uma entrada. Qual foi o valor recebido?" else "Me conte sobre essa despesa. Você pode escrever, anexar uma foto ou escolher um áudio.",modifier=Modifier.padding(12.dp),fontSize=12.sp,color=Ink)
                                }
                                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                    Button(onClick={kind="expense"},colors=ButtonDefaults.buttonColors(containerColor=if(kind=="expense") Color(0xFFB65A4A) else Color(0xFFDCE7E0))) { Text("Despesa",color=if(kind=="expense") Color.White else Ink) }
                                    Button(onClick={kind="income"},colors=ButtonDefaults.buttonColors(containerColor=if(kind=="income") Forest else Color(0xFFDCE7E0))) { Text("Entrada",color=if(kind=="income") Color.White else Ink) }
                                }
                                Surface(shape=RoundedCornerShape(16.dp),color=Color.White,modifier=Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                        Text("Você",fontSize=10.sp,color=Forest,fontWeight=FontWeight.Bold)
                                        OutlinedTextField(value=description,onValueChange={description=it},label={Text("Ex.: mercado, salário, combustível...")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                                        OutlinedTextField(value=amount,onValueChange={amount=it},label={Text("Valor em reais (R$)")},modifier=Modifier.fillMaxWidth(),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                                        OutlinedTextField(value=transactionInstallments,onValueChange={transactionInstallments=it},label={Text("Parcelas (1 a 48)")},modifier=Modifier.fillMaxWidth(),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                                    }
                                }
                                Text("Anexos da conversa",fontSize=12.sp,fontWeight=FontWeight.SemiBold,color=Ink)
                                Row(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()) {
                                    Button(onClick={photoPicker.launch()},modifier=Modifier.weight(1f),contentPadding=androidx.compose.foundation.layout.PaddingValues(horizontal=4.dp,vertical=9.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFE7F0FA),contentColor=Color(0xFF245D96))) { Text("📷 Foto",fontSize=11.sp,fontWeight=FontWeight.SemiBold) }
                                    Button(onClick={audioPicker.launch()},modifier=Modifier.weight(1f),contentPadding=androidx.compose.foundation.layout.PaddingValues(horizontal=4.dp,vertical=9.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFF0EAFE),contentColor=Color(0xFF6842A8))) { Text("🎙 Áudio",fontSize=11.sp,fontWeight=FontWeight.SemiBold) }
                                    Button(onClick={pdfPicker.launch()},modifier=Modifier.weight(1f),contentPadding=androidx.compose.foundation.layout.PaddingValues(horizontal=4.dp,vertical=9.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFFFF0E5),contentColor=Color(0xFFA34E25))) { Text("📄 PDF",fontSize=11.sp,fontWeight=FontWeight.SemiBold) }
                                }
                                pendingAttachments.forEach { attachment ->
                                    Surface(shape=RoundedCornerShape(12.dp),color=Color.White) {
                                        Row(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=7.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                            Text((when { attachment.mimeType.startsWith("image/") -> "📷 "; attachment.mimeType == "application/pdf" -> "📄 "; else -> "🎧 " })+attachment.name,fontSize=11.sp,color=Ink,modifier=Modifier.weight(1f))
                                            TextButton(enabled=analyzingAttachment==null,onClick={analyzeAttachment(attachment)}) { Text(if(analyzingAttachment==attachment.name) "Lendo..." else "Ler com IA",color=Forest,fontSize=10.sp) }
                                            TextButton(onClick={pendingAttachments=pendingAttachments.filterNot { it===attachment }}) { Text("Remover",color=Color(0xFFB3261E),fontSize=10.sp) }
                                        }
                                    }
                                }
                                Text("Foto: comprovantes e recibos • Áudio: escolha um arquivo gravado • PDF: extratos. Limite de 15 MB por arquivo. A leitura não salva nada sem sua confirmação.",fontSize=10.sp,color=Muted)
                                if (aiSummary != null) {
                                    Surface(shape=RoundedCornerShape(14.dp),color=Color.White,modifier=Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                                            Text("Leitura da IA",fontWeight=FontWeight.Bold,color=Forest,fontSize=13.sp)
                                            Text(aiSummary!!,fontSize=12.sp,color=Ink)
                                            aiWarnings.forEach { warning -> Text("Atenção: " + warning,fontSize=10.sp,color=Color(0xFF9A5B00)) }
                                            aiSuggestions.forEachIndexed { index, suggestion ->
                                                Surface(shape=RoundedCornerShape(10.dp),color=Color(0xFFF3F7F4),modifier=Modifier.fillMaxWidth()) {
                                                    Column(Modifier.padding(9.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                                        OutlinedTextField(value=suggestion.description,onValueChange={ value -> aiSuggestions=aiSuggestions.toMutableList().also { it[index]=suggestion.copy(description=value) } },label={Text("Descrição")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                                                        OutlinedTextField(value=suggestion.amount.toString(),onValueChange={ value -> aiSuggestions=aiSuggestions.toMutableList().also { it[index]=suggestion.copy(amount=value.replace(",",".").toDoubleOrNull() ?: 0.0) } },label={Text("Valor (R$)")},modifier=Modifier.fillMaxWidth(),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                                                        OutlinedTextField(value=suggestion.date.orEmpty(),onValueChange={ value -> aiSuggestions=aiSuggestions.toMutableList().also { it[index]=suggestion.copy(date=value.ifBlank { null }) } },label={Text("Data (AAAA-MM-DD)")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                                                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                                            TextButton(onClick={aiSuggestions=aiSuggestions.toMutableList().also { it[index]=suggestion.copy(kind="expense") }}) { Text(if(suggestion.kind=="expense") "✓ Despesa" else "Despesa",color=if(suggestion.kind=="expense") Forest else Muted) }
                                                            TextButton(onClick={aiSuggestions=aiSuggestions.toMutableList().also { it[index]=suggestion.copy(kind="income") }}) { Text(if(suggestion.kind=="income") "✓ Entrada" else "Entrada",color=if(suggestion.kind=="income") Forest else Muted) }
                                                        }
                                                        if(!suggestion.merchant.isNullOrBlank()) Text("Estabelecimento: "+suggestion.merchant,fontSize=10.sp,color=Muted)
                                                        Text("Confiança da leitura: "+suggestion.confidence,fontSize=10.sp,color=Muted)
                                                        Button(enabled=!busy&&suggestion.description.isNotBlank()&&suggestion.amount>0,onClick={
                                                            scope.launch {
                                                                busy=true
                                                                try {
                                                                    val centsValue=(suggestion.amount*100).toLong()
                                                                    val id=repository.addTransaction(suggestion.description,centsValue,suggestion.kind,1,suggestion.date)
                                                                    if (index == 0) pendingAttachments.firstOrNull()?.let { repository.uploadTransactionAttachment(id,it.name,it.mimeType,it.bytes) }
                                                                    aiSuggestions=aiSuggestions.filterIndexed { i,_ -> i!=index }
                                                                    message="Lançamento confirmado e salvo."
                                                                    refresh()
                                                                } catch(e:Throwable) { message=e.message ?: "Não foi possível salvar a sugestão." }
                                                                finally { busy=false }
                                                            }
                                                        },colors=ButtonDefaults.buttonColors(containerColor=Forest)) { Text("Confirmar e salvar") }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick={resetForm()}){Text("Cancelar")}
                                    Button(enabled=!busy && description.isNotBlank() && cents(amount)>0,onClick={
                                        scope.launch { busy=true; try { val transactionId=repository.addTransaction(description,cents(amount),kind,transactionInstallments.toIntOrNull() ?: 1); pendingAttachments.forEach { repository.uploadTransactionAttachment(transactionId,it.name,it.mimeType,it.bytes) };transactionInstallments="1";resetForm();refresh() } catch(e:Throwable){message=e.message ?: "Não foi possível salvar o registro."} finally{busy=false} }
                                    },colors=ButtonDefaults.buttonColors(containerColor=Forest)){Text(if(busy)"Enviando..." else "Enviar registro")}
                                }
                            }
                        }
                    }
                    Text("Últimos lançamentos",fontSize=16.sp,fontWeight=FontWeight.Bold,color=Ink)
                    if(loading) Box(Modifier.fillMaxWidth().padding(16.dp),contentAlignment=Alignment.Center){CircularProgressIndicator(color=Forest)}
                    else if(transactions.isEmpty()) Text("Ainda não há lançamentos. Registre sua primeira receita ou despesa.",color=Muted,fontSize=12.sp)
                    else transactions.take(12).forEach { item ->
                        Surface(shape=RoundedCornerShape(13.dp),color=Color.White,modifier=Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)){Text(item.description,color=Ink,fontSize=13.sp);if(item.installments>1) Text(item.installments.toString()+" parcelas",color=Muted,fontSize=10.sp)}
                                Text((if(item.kind=="income") "+" else "-")+money(item.amountMinor),color=if(item.kind=="income") Forest else Color(0xFFB65A4A),fontWeight=FontWeight.Bold,fontSize=12.sp)
                            }
                        }
                    }
                }

                FinanceTab.REPORTS -> {
                    Text("Relatório mensal",fontSize=19.sp,fontWeight=FontWeight.Bold,color=Ink)
                    OutlinedTextField(value=reportMonth,onValueChange={reportMonth=it},label={Text("Mês (AAAA-MM)")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                    val monthRows = transactions.filter { it.occurredOn.startsWith(reportMonth) }
                    val monthIncome = monthRows.filter { it.kind=="income" }.sumOf { it.amountMinor }
                    val monthExpenses = monthRows.filter { it.kind=="expense" }.sumOf { it.amountMinor }
                    Surface(shape=RoundedCornerShape(16.dp),color=Forest,modifier=Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Text("Saldo do mês",color=Color.White.copy(alpha=.8f),fontSize=11.sp)
                            Text(money(monthIncome-monthExpenses),color=Color.White,fontSize=26.sp,fontWeight=FontWeight.Bold)
                            Text("Receitas: " + money(monthIncome),color=Color.White,fontSize=13.sp)
                            Text("Despesas: " + money(monthExpenses),color=Color.White,fontSize=13.sp)
                        }
                    }
                    Text(monthRows.size.toString()+" lançamentos no período",color=Muted,fontSize=12.sp)
                    monthRows.forEach { item -> Surface(shape=RoundedCornerShape(12.dp),color=Color.White,modifier=Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp),horizontalArrangement=Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)){Text(item.description,color=Ink,fontSize=13.sp);Text(item.occurredOn,color=Muted,fontSize=10.sp)}
                            Text((if(item.kind=="income") "+" else "-")+money(item.amountMinor),color=if(item.kind=="income") Forest else Color(0xFFB65A4A),fontWeight=FontWeight.Bold,fontSize=12.sp)
                        }
                    } }
                    if(monthRows.isEmpty()&&!loading) Text("Nenhum lançamento encontrado para esse mês.",color=Muted,fontSize=12.sp)
                }
                FinanceTab.ACCOUNTS -> {
                    Text("Minhas contas",fontSize=19.sp,fontWeight=FontWeight.Bold,color=Ink)
                    Button(onClick={showForm=!showForm},colors=ButtonDefaults.buttonColors(containerColor=Forest)){Text("+ Adicionar conta")}
                    if(showForm) {
                        OutlinedTextField(value=fieldA,onValueChange={fieldA=it},label={Text("Nome (ex.: Banco, carteira, dinheiro)")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(value=fieldB,onValueChange={fieldB=it},label={Text("Tipo: checking, savings, cash, wallet")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(value=fieldC,onValueChange={fieldC=it},label={Text("Saldo inicial (R$)")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                        Button(enabled=!busy && fieldA.isNotBlank() && cents(fieldC)>=0,onClick={scope.launch { busy=true;try{repository.addAccount(fieldA,fieldB.ifBlank{"checking"},cents(fieldC));resetForm();refresh()}catch(e:Throwable){message=e.message}finally{busy=false} }},colors=ButtonDefaults.buttonColors(containerColor=Forest)){Text("Salvar conta")}
                    }
                    accounts.forEach { a -> Surface(shape=RoundedCornerShape(14.dp),color=Color.White,modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(14.dp)){Text(a.name,fontWeight=FontWeight.SemiBold,color=Ink);Text(a.type+" • saldo inicial "+money(a.balanceMinor),fontSize=12.sp,color=Muted)} } }
                    if(accounts.isEmpty()&&!loading) Text("Nenhuma conta cadastrada.",color=Muted)
                }
                FinanceTab.CARDS -> {
                    Text("Cartões de crédito",fontSize=19.sp,fontWeight=FontWeight.Bold,color=Ink)
                    Button(onClick={showForm=!showForm},colors=ButtonDefaults.buttonColors(containerColor=Forest)){Text("+ Adicionar cartão")}
                    if(showForm) {
                        OutlinedTextField(value=fieldA,onValueChange={fieldA=it},label={Text("Nome do cartão")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(value=fieldB,onValueChange={fieldB=it},label={Text("Banco / emissor")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(value=fieldC,onValueChange={fieldC=it},label={Text("Limite (R$)")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                        OutlinedTextField(value=fieldD,onValueChange={fieldD=it},label={Text("Fechamento e vencimento (ex.: 10,20)")},modifier=Modifier.fillMaxWidth())
                        Button(enabled=!busy&&fieldA.isNotBlank()&&cents(fieldC)>0&&fieldD.contains(","),onClick={scope.launch{busy=true;try{val p=fieldD.split(",");repository.addCard(fieldA,fieldB,cents(fieldC),p[0].trim().toInt(),p[1].trim().toInt());resetForm();refresh()}catch(e:Throwable){message=e.message}finally{busy=false}}},colors=ButtonDefaults.buttonColors(containerColor=Forest)){Text("Salvar cartão")}
                    }
                    cards.forEach { c -> Surface(shape=RoundedCornerShape(15.dp),color=Forest,modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Text(c.name,color=Color.White,fontWeight=FontWeight.Bold);Text(c.issuer,color=Color.White.copy(alpha=.8f),fontSize=12.sp);Text("Limite "+money(c.limitMinor),color=Color.White,fontSize=18.sp,fontWeight=FontWeight.SemiBold);Text("Fecha dia ${c.closingDay} • vence dia ${c.dueDay}",color=Color.White.copy(alpha=.8f),fontSize=11.sp)} } }
                    if(cards.isEmpty()&&!loading) Text("Nenhum cartão cadastrado.",color=Muted)
                }
                FinanceTab.RECURRING -> {
                    Text("Despesas fixas",fontSize=19.sp,fontWeight=FontWeight.Bold,color=Ink)
                    Button(onClick={showForm=!showForm},colors=ButtonDefaults.buttonColors(containerColor=Forest)){Text("+ Nova despesa fixa")}
                    if(showForm) {
                        OutlinedTextField(value=fieldA,onValueChange={fieldA=it},label={Text("Descrição (aluguel, internet...)")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(value=fieldB,onValueChange={fieldB=it},label={Text("Valor mensal (R$)")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                        OutlinedTextField(value=fieldC,onValueChange={fieldC=it},label={Text("Dia do vencimento (1 a 31)")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                        OutlinedTextField(value=fieldD,onValueChange={fieldD=it},label={Text("Forma de pagamento")},modifier=Modifier.fillMaxWidth())
                        Button(enabled=!busy&&fieldA.isNotBlank()&&cents(fieldB)>0&&fieldC.toIntOrNull()!=null,onClick={scope.launch{busy=true;try{repository.addRecurring(fieldA,cents(fieldB),fieldC.toInt(),fieldD);resetForm();refresh()}catch(e:Throwable){message=e.message}finally{busy=false}}},colors=ButtonDefaults.buttonColors(containerColor=Forest)){Text("Salvar despesa fixa")}
                    }
                    recurring.forEach { r -> Surface(shape=RoundedCornerShape(14.dp),color=Color.White,modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(14.dp)){Text(r.name,fontWeight=FontWeight.SemiBold,color=Ink);Text("${money(r.amountMinor)} • vence dia ${r.dueDay} • ${r.paymentMethod}",fontSize=12.sp,color=Muted)} } }
                    if(recurring.isEmpty()&&!loading) Text("Nenhuma despesa fixa cadastrada.",color=Muted)
                }
                FinanceTab.DEBTS -> {
                    Text("Dívidas e parcelamentos",fontSize=19.sp,fontWeight=FontWeight.Bold,color=Ink)
                    Button(onClick={showForm=!showForm},colors=ButtonDefaults.buttonColors(containerColor=Forest)){Text("+ Adicionar dívida")}
                    if(showForm) {
                        OutlinedTextField(value=fieldA,onValueChange={fieldA=it},label={Text("Descrição da dívida / compra")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(value=fieldB,onValueChange={fieldB=it},label={Text("Credor / cartão")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(value=fieldC,onValueChange={fieldC=it},label={Text("Valor total (R$)")},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                        OutlinedTextField(value=fieldD,onValueChange={fieldD=it},label={Text("Saldo restante e parcelas (ex.: 500,5)")},modifier=Modifier.fillMaxWidth())
                        Button(enabled=!busy&&fieldA.isNotBlank()&&cents(fieldC)>0&&fieldD.contains(","),onClick={scope.launch{busy=true;try{val p=fieldD.split(",");repository.addDebt(fieldA,fieldB,cents(fieldC),cents(p[0]),p[1].trim().toInt());resetForm();refresh()}catch(e:Throwable){message=e.message}finally{busy=false}}},colors=ButtonDefaults.buttonColors(containerColor=Forest)){Text("Salvar dívida")}
                    }
                    debts.forEach { d -> Surface(shape=RoundedCornerShape(14.dp),color=Color.White,modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(14.dp)){Text(d.name,fontWeight=FontWeight.SemiBold,color=Ink);Text(d.creditor,color=Muted,fontSize=11.sp);Text("Restante: ${money(d.remainingMinor)} • ${d.installmentsLeft} parcelas",fontSize=12.sp,color=Ink)} } }
                    if(debts.isEmpty()&&!loading) Text("Nenhuma dívida em aberto cadastrada.",color=Muted)
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                Text("Conta protegida • $email",color=Muted,fontSize=9.sp)
                TextButton(onClick={refresh()}){Text("Atualizar",color=Forest,fontSize=11.sp)}
            }
        }
    }
}
