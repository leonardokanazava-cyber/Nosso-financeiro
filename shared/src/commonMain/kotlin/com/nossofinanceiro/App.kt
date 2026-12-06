package com.nossofinanceiro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import com.nossofinanceiro.data.FinanceChatRepository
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
private data class ChatLine(val sender: String, val text: String)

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
                                AuthScreen.SIGN_UP -> runAuth({ repository.signUp(name, email, password) }, "Cadastro enviado! Confira seu e-mail para confirmar a conta.") { authenticated = repository.hasSession() }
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
    var showAssistant by remember { mutableStateOf(false) }
    val chatRepository = remember { FinanceChatRepository() }
    var chatConversationId by remember { mutableStateOf<String?>(null) }
    var chatInput by remember { mutableStateOf("") }
    var chatBusy by remember { mutableStateOf(false) }
    var chatLines by remember { mutableStateOf(listOf(ChatLine("assistant", "Olá! 🌿 Pode me contar o que entrou ou saiu. Por exemplo: “Gastei R$ 85 no mercado no Pix”. Eu vou conversar com você e pedir confirmação antes de registrar."))) }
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
    LaunchedEffect(Unit) {
        refresh()
        try {
            val savedChat = chatRepository.loadHistory()
            chatConversationId = savedChat.conversationId
            if (savedChat.messages.isNotEmpty()) {
                chatLines = savedChat.messages.map { ChatLine(it.first, it.second) }
            }
        } catch (_: Throwable) { }
    }
    val income = transactions.filter { it.kind == "income" }.sumOf { it.amountMinor }
    val expenses = transactions.filter { it.kind == "expense" }.sumOf { it.amountMinor }
    val balance = income - expenses
    fun money(value: Long): String {
        val abs = kotlin.math.abs(value)
        return (if (value < 0) "-R$ " else "R$ ") + (abs / 100).toString() + "," + (abs % 100).toString().padStart(2, '0')
    }
    fun sendAssistantMessage() {
        val text = chatInput.trim()
        if (text.isBlank() || chatBusy) return
        chatInput = ""
        chatLines = chatLines + ChatLine("user", text)
        scope.launch {
            chatBusy = true
            try {
                val response = chatRepository.send(text, chatConversationId)
                chatConversationId = response.conversationId
                chatLines = chatLines + ChatLine("assistant", response.reply)
                refresh()
            } catch (e: Throwable) {
                chatLines = chatLines + ChatLine("assistant", e.message ?: "Não consegui enviar agora. Tente novamente.")
            } finally { chatBusy = false }
        }
    }
    fun resetForm() { showForm = false; aiSuggestions = emptyList(); aiSummary = null; aiWarnings = emptyList(); fieldA = ""; fieldB = ""; fieldC = ""; fieldD = ""; description = ""; amount = ""; pendingAttachments = emptyList() }

    Surface(modifier = Modifier.fillMaxSize(), color = Canvas) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val desktopLayout = maxWidth >= 1000.dp
            Row(Modifier.fillMaxSize()) {
                if (desktopLayout) {
                    Column(
                        Modifier.width(224.dp).fillMaxHeight().background(Color.White).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("💼 Nosso\nFinanceiro", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Forest)
                        Spacer(Modifier.height(18.dp))
                        listOf(
                            FinanceTab.HOME to "⌂  Visão geral",
                            FinanceTab.REPORTS to "☷  Lançamentos",
                            FinanceTab.ACCOUNTS to "▤  Contas",
                            FinanceTab.CARDS to "▣  Cartões",
                            FinanceTab.RECURRING to "↻  Despesas fixas",
                            FinanceTab.DEBTS to "▤  Dívidas"
                        ).forEach { (destination, label) ->
                            Surface(
                                onClick = { tab = destination; showForm = false; message = null },
                                color = if (tab == destination) Color(0xFFE4F3EC) else Color.Transparent,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(label, Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
                                    color = if (tab == destination) Forest else Ink,
                                    fontSize = 14.sp, fontWeight = if (tab == destination) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text("Conta protegida", color = Muted, fontSize = 11.sp)
                    }
                }
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(if (desktopLayout) "Bom dia!" else "Nosso Financeiro", fontSize = if (desktopLayout) 27.sp else 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                    if (desktopLayout) Text("Aqui está o resumo das suas finanças.", fontSize = 13.sp, color = Muted)
                }
                Box {
                    TextButton(onClick = { accountMenuExpanded = true }) { Text("Conta ▾", color = Forest, fontWeight = FontWeight.SemiBold) }
                    DropdownMenu(expanded = accountMenuExpanded, onDismissRequest = { accountMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Trocar de conta") }, onClick = { accountMenuExpanded = false; onSignOut() })
                        DropdownMenuItem(text = { Text("Desconectar esta conta") }, onClick = { accountMenuExpanded = false; onSignOut() })
                    }
                }
            }
            if (message != null) Text(message!!, color = Color(0xFFB3261E), fontSize = 12.sp)
            when(tab) {
                FinanceTab.HOME -> {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val wide = maxWidth >= 760.dp
                        @Composable fun BalanceCard() {
                            Surface(shape=RoundedCornerShape(26.dp),color=Forest,modifier=Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(22.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                                    Text("SALDO ATUAL",color=Color.White.copy(alpha=.78f),fontSize=11.sp,fontWeight=FontWeight.SemiBold)
                                    Text(if(loading) "Carregando..." else money(balance),color=Color.White,fontSize=32.sp,fontWeight=FontWeight.Bold)
                                    if (wide) {
                                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                                            Column(Modifier.weight(1f)) { Text("Entradas",color=Color.White.copy(alpha=.78f),fontSize=12.sp); Text(money(income),color=Color.White,fontWeight=FontWeight.Bold,fontSize=17.sp) }
                                            Column(Modifier.weight(1f)) { Text("Saídas",color=Color.White.copy(alpha=.78f),fontSize=12.sp); Text(money(expenses),color=Color.White,fontWeight=FontWeight.Bold,fontSize=17.sp) }
                                        }
                                    }
                                }
                            }
                        }
                        @Composable fun QuickActions() {
                            Row(horizontalArrangement=Arrangement.spacedBy(9.dp),modifier=Modifier.fillMaxWidth()) {
                                Button(onClick={kind="income";showForm=true},modifier=Modifier.weight(1f).height(50.dp),shape=RoundedCornerShape(16.dp),colors=ButtonDefaults.buttonColors(containerColor=Forest)){Text("+ Receita")}
                                Button(onClick={kind="expense";showForm=true},modifier=Modifier.weight(1f).height(50.dp),shape=RoundedCornerShape(16.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFB65A4A))){Text("+ Despesa")}
                            }
                        }
                        @Composable fun AssistantCard() {
                            Surface(shape=RoundedCornerShape(22.dp),color=Color.White,modifier=Modifier.fillMaxWidth(),shadowElevation=2.dp) {
                                Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                                        Box(Modifier.size(40.dp).background(Color(0xFFE4F3EC),CircleShape),contentAlignment=Alignment.Center){Text("✦",color=Forest,fontSize=22.sp)}
                                        Column(Modifier.weight(1f)) { Text("Assistente financeiro",fontWeight=FontWeight.Bold,color=Ink,fontSize=15.sp); Text("Conversa inteligente • seus dados protegidos",color=Muted,fontSize=10.sp) }
                                        TextButton(onClick={chatConversationId=null;chatLines=listOf(ChatLine("assistant","Nova conversa iniciada. Como posso ajudar?"))}) { Text("Nova",color=Forest,fontSize=11.sp) }
                                    }
                                    Column(Modifier.fillMaxWidth().height(if(wide) 330.dp else 270.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                        chatLines.forEach { line ->
                                            Row(Modifier.fillMaxWidth(),horizontalArrangement=if(line.sender=="user") Arrangement.End else Arrangement.Start) {
                                                Surface(shape=RoundedCornerShape(15.dp),color=if(line.sender=="user") Color(0xFFE2F2E9) else Color(0xFFF1F4F2),modifier=Modifier.widthIn(max=if(wide) 340.dp else 290.dp)) {
                                                    Text(line.text,Modifier.padding(11.dp),fontSize=12.sp,color=Ink)
                                                }
                                            }
                                        }
                                        if(chatBusy) Text("Assistente está pensando…",fontSize=11.sp,color=Muted)
                                    }
                                    Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.fillMaxWidth()) {
                                        Button(onClick={photoPicker.launch()},modifier=Modifier.weight(1f),contentPadding=androidx.compose.foundation.layout.PaddingValues(horizontal=2.dp,vertical=7.dp),shape=RoundedCornerShape(12.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFE7F0FA),contentColor=Color(0xFF245D96))){Text("📷 Foto",fontSize=10.sp)}
                                        Button(onClick={audioPicker.launch()},modifier=Modifier.weight(1f),contentPadding=androidx.compose.foundation.layout.PaddingValues(horizontal=2.dp,vertical=7.dp),shape=RoundedCornerShape(12.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFF0EAFE),contentColor=Color(0xFF6842A8))){Text("🎙 Áudio",fontSize=10.sp)}
                                        Button(onClick={pdfPicker.launch()},modifier=Modifier.weight(1f),contentPadding=androidx.compose.foundation.layout.PaddingValues(horizontal=2.dp,vertical=7.dp),shape=RoundedCornerShape(12.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFFFF0E5),contentColor=Color(0xFFA34E25))){Text("📄 PDF",fontSize=10.sp)}
                                    }
                                    pendingAttachments.forEach { attachment ->
                                        Row(Modifier.fillMaxWidth().background(Canvas,RoundedCornerShape(10.dp)).padding(7.dp),verticalAlignment=Alignment.CenterVertically) {
                                            Text(attachment.name,Modifier.weight(1f),fontSize=10.sp,color=Ink)
                                            TextButton(enabled=analyzingAttachment==null,onClick={analyzeAttachment(attachment)}){Text(if(analyzingAttachment==attachment.name) "Lendo..." else "Analisar",fontSize=10.sp,color=Forest)}
                                            TextButton(onClick={pendingAttachments=pendingAttachments.filterNot{it===attachment}}){Text("×",color=Muted)}
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                                        OutlinedTextField(value=chatInput,onValueChange={chatInput=it},modifier=Modifier.weight(1f),placeholder={Text("Digite uma mensagem…",fontSize=12.sp)},singleLine=true,shape=RoundedCornerShape(16.dp),enabled=!chatBusy)
                                        Button(onClick={sendAssistantMessage()},enabled=!chatBusy&&chatInput.isNotBlank(),modifier=Modifier.size(48.dp),shape=CircleShape,contentPadding=androidx.compose.foundation.layout.PaddingValues(0.dp),colors=ButtonDefaults.buttonColors(containerColor=Forest)){Text("➤",fontSize=18.sp)}
                                    }
                                    Text("O assistente pergunta e pede sua confirmação antes de registrar.",fontSize=9.sp,color=Muted)
                                }
                            }
                        }
                        @Composable fun FlowCard() {
                            Surface(shape=RoundedCornerShape(20.dp),color=Color.White,modifier=Modifier.fillMaxWidth(),shadowElevation=1.dp) {
                                Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                                    Text("Fluxo financeiro",fontSize=15.sp,fontWeight=FontWeight.Bold,color=Ink)
                                    val total=maxOf(income,expenses,1L).toFloat()
                                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                                            Text("Entradas",fontSize=11.sp,color=Muted)
                                            Box(Modifier.fillMaxWidth().height(10.dp).background(Color(0xFFE7EEE9),RoundedCornerShape(8.dp))) { Box(Modifier.fillMaxWidth((income.toFloat()/total).coerceIn(0f,1f)).height(10.dp).background(Color(0xFF28A879),RoundedCornerShape(8.dp))) }
                                            Text(money(income),fontSize=12.sp,fontWeight=FontWeight.SemiBold,color=Forest)
                                        }
                                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                                            Text("Saídas",fontSize=11.sp,color=Muted)
                                            Box(Modifier.fillMaxWidth().height(10.dp).background(Color(0xFFF4E8E5),RoundedCornerShape(8.dp))) { Box(Modifier.fillMaxWidth((expenses.toFloat()/total).coerceIn(0f,1f)).height(10.dp).background(Color(0xFFCF7664),RoundedCornerShape(8.dp))) }
                                            Text(money(expenses),fontSize=12.sp,fontWeight=FontWeight.SemiBold,color=Color(0xFFB65A4A))
                                        }
                                    }
                                }
                            }
                        }
                        @Composable fun RecentTransactions() {
                            Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                    Text("Lançamentos recentes",fontSize=17.sp,fontWeight=FontWeight.Bold,color=Ink)
                                    TextButton(onClick={tab=FinanceTab.REPORTS}){Text("Ver todos ›",color=Forest,fontSize=11.sp)}
                                }
                                if(loading) Box(Modifier.fillMaxWidth().padding(16.dp),contentAlignment=Alignment.Center){CircularProgressIndicator(color=Forest)}
                                else if(transactions.isEmpty()) Text("Ainda não há lançamentos. Registre sua primeira receita ou despesa.",color=Muted,fontSize=12.sp)
                                else transactions.take(6).forEach { item ->
                                    Surface(shape=RoundedCornerShape(15.dp),color=Color.White,modifier=Modifier.fillMaxWidth()) {
                                        Row(Modifier.padding(13.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                            Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                                Box(Modifier.size(34.dp).background(if(item.kind=="income") Color(0xFFE4F5EB) else Color(0xFFFFECE9),CircleShape),contentAlignment=Alignment.Center){Text(if(item.kind=="income") "↗" else "↘",color=if(item.kind=="income") Forest else Color(0xFFB65A4A),fontSize=18.sp)}
                                                Column { Text(item.description,color=Ink,fontSize=13.sp,fontWeight=FontWeight.SemiBold); Text(if(item.kind=="income") "Receita" else "Despesa",color=Muted,fontSize=10.sp) }
                                            }
                                            Text((if(item.kind=="income") "+" else "-")+money(item.amountMinor),color=if(item.kind=="income") Forest else Color(0xFFB65A4A),fontWeight=FontWeight.Bold,fontSize=12.sp)
                                        }
                                    }
                                }
                            }
                        }
                        Column(verticalArrangement=Arrangement.spacedBy(13.dp),modifier=Modifier.fillMaxWidth()) {
                            if(wide) {
                                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp),verticalAlignment=Alignment.Top) {
                                    Column(Modifier.weight(1.35f),verticalArrangement=Arrangement.spacedBy(13.dp)) {
                                        BalanceCard(); QuickActions(); FlowCard(); RecentTransactions()
                                    }
                                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(13.dp)) { AssistantCard() }
                                }
                            } else {
                                BalanceCard()
                                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                                    Surface(Modifier.weight(1f), shape=RoundedCornerShape(17.dp), color=Color(0xFFE5F6ED)) {
                                        Column(Modifier.padding(13.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                            Text("↗  Entradas", color=Forest, fontSize=12.sp, fontWeight=FontWeight.Medium)
                                            Text(money(income), color=Ink, fontSize=15.sp, fontWeight=FontWeight.Bold)
                                        }
                                    }
                                    Surface(Modifier.weight(1f), shape=RoundedCornerShape(17.dp), color=Color(0xFFFFEDEF)) {
                                        Column(Modifier.padding(13.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                            Text("↓  Saídas", color=Color(0xFFB94D5B), fontSize=12.sp, fontWeight=FontWeight.Medium)
                                            Text(money(expenses), color=Ink, fontSize=15.sp, fontWeight=FontWeight.Bold)
                                        }
                                    }
                                }
                                RecentTransactions()
                                if (showAssistant) AssistantCard() else {
                                    Button(onClick={showAssistant=true}, modifier=Modifier.fillMaxWidth().height(48.dp), shape=RoundedCornerShape(18.dp), colors=ButtonDefaults.buttonColors(containerColor=Forest)) {
                                        Text("☏  Conversar com o assistente")
                                    }
                                }
                            }
                            if(showForm) {
                                Surface(shape=RoundedCornerShape(22.dp),color=Color(0xFFEAF3EE),modifier=Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                                        Text("Novo registro",fontSize=17.sp,fontWeight=FontWeight.Bold,color=Ink)
                                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                            Button(onClick={kind="expense"},colors=ButtonDefaults.buttonColors(containerColor=if(kind=="expense") Color(0xFFB65A4A) else Color(0xFFDCE7E0))){Text("Despesa",color=if(kind=="expense") Color.White else Ink)}
                                            Button(onClick={kind="income"},colors=ButtonDefaults.buttonColors(containerColor=if(kind=="income") Forest else Color(0xFFDCE7E0))){Text("Entrada",color=if(kind=="income") Color.White else Ink)}
                                        }
                                        OutlinedTextField(value=description,onValueChange={description=it},label={Text("Descrição")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                                        OutlinedTextField(value=amount,onValueChange={amount=it},label={Text("Valor em reais (R$)")},modifier=Modifier.fillMaxWidth(),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                                        OutlinedTextField(value=transactionInstallments,onValueChange={transactionInstallments=it},label={Text("Parcelas (1 a 48)")},modifier=Modifier.fillMaxWidth(),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                            TextButton(onClick={resetForm()}){Text("Cancelar")}
                                            Button(enabled=!busy&&description.isNotBlank()&&cents(amount)>0,onClick={
                                                scope.launch { busy=true;try{val transactionId=repository.addTransaction(description,cents(amount),kind,transactionInstallments.toIntOrNull()?:1);pendingAttachments.forEach{repository.uploadTransactionAttachment(transactionId,it.name,it.mimeType,it.bytes)};transactionInstallments="1";resetForm();refresh()}catch(e:Throwable){message=e.message?:"Não foi possível salvar o registro."}finally{busy=false} }
                                            },colors=ButtonDefaults.buttonColors(containerColor=Forest)){Text(if(busy)"Salvando..." else "Salvar lançamento")}
                                        }
                                    }
                                }
                            }
                            if(aiSummary!=null) Surface(shape=RoundedCornerShape(16.dp),color=Color.White,modifier=Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(13.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                    Text("Leitura da IA",fontWeight=FontWeight.Bold,color=Forest)
                                    Text(aiSummary!!,fontSize=12.sp,color=Ink)
                                    aiWarnings.forEach{Text("Atenção: "+it,fontSize=10.sp,color=Color(0xFF9A5B00))}
                                    aiSuggestions.forEachIndexed{index,suggestion ->
                                        Text(suggestion.description+" • "+money((suggestion.amount*100).toLong()),fontSize=12.sp,color=Ink)
                                        Button(enabled=!busy&&suggestion.description.isNotBlank()&&suggestion.amount>0,onClick={
                                            scope.launch { busy=true;try{val id=repository.addTransaction(suggestion.description,(suggestion.amount*100).toLong(),suggestion.kind,1,suggestion.date);if(index==0)pendingAttachments.firstOrNull()?.let{repository.uploadTransactionAttachment(id,it.name,it.mimeType,it.bytes)};aiSuggestions=aiSuggestions.filterIndexed{i,_->i!=index};message="Lançamento confirmado e salvo.";refresh()}catch(e:Throwable){message=e.message?:"Não foi possível salvar a sugestão."}finally{busy=false} }
                                        },colors=ButtonDefaults.buttonColors(containerColor=Forest)){Text("Confirmar "+suggestion.description)}
                                    }
                                }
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
            if (!desktopLayout) {
                Row(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp)).padding(vertical=5.dp), horizontalArrangement=Arrangement.SpaceEvenly, verticalAlignment=Alignment.CenterVertically) {
                    listOf(FinanceTab.HOME to "⌂\nInício", FinanceTab.REPORTS to "☷\nLançamentos", FinanceTab.ACCOUNTS to "◉\nContas", FinanceTab.CARDS to "▣\nCartões", FinanceTab.DEBTS to "⚙\nMais").forEach { (destination, label) ->
                        TextButton(onClick={tab=destination;showForm=false;showAssistant=false;message=null}, contentPadding=androidx.compose.foundation.layout.PaddingValues(horizontal=3.dp,vertical=3.dp)) {
                            Text(label, color=if(tab==destination) Forest else Muted, fontSize=9.sp, fontWeight=if(tab==destination) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                Text("Conta protegida • $email",color=Muted,fontSize=9.sp)
                TextButton(onClick={refresh()}){Text("Atualizar",color=Forest,fontSize=11.sp)}
            }
        }
    }
}
}
}
