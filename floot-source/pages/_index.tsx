import React, { useEffect, useRef, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowDownLeft, ArrowUpRight, BarChart3, Bell, CalendarDays, Check, CircleHelp, CreditCard, FileText, Home, ImagePlus, LogOut, MessageCircle, Mic, MicOff, MoreHorizontal, Paperclip, PiggyBank, Send, ShieldCheck, Sparkles, Wallet, X, Copy, Users } from "lucide-react";
import { Button } from "../components/Button";
import { Input } from "../components/Input";
import { Badge } from "../components/Badge";
import { useAuth } from "../helpers/useAuth";
import { getChatConversations } from "../endpoints/chat/conversations_GET.schema";
import { getChatHistory } from "../endpoints/chat/history_GET.schema";
import { postChatSend } from "../endpoints/chat/send_POST.schema";
import { postChatUpload } from "../endpoints/chat/upload_POST.schema";
import { postFinanceInvite } from "../endpoints/finance/invite_POST.schema";
import { getFinanceOverview } from "../endpoints/finance/overview_GET.schema";
import styles from "./_index.module.css";

type Tab = "chat" | "overview" | "commitments";
const money = (n: number) => n.toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
const timeLabel = (value: Date | string) => new Date(value).toLocaleTimeString("pt-BR", { hour: "2-digit", minute: "2-digit" });

export default function HomePage() {
  const { authState, logout } = useAuth();
  const queryClient = useQueryClient();
  const user = authState.type === "authenticated" ? authState.user : null;
  const [tab, setTab] = useState<Tab>("chat");
  const [message, setMessage] = useState("");
  const [conversationId, setConversationId] = useState<number | null>(null);
  const [forceNewConversation, setForceNewConversation] = useState(false);
  const [file, setFile] = useState<File | null>(null);
  const [showProfile, setShowProfile] = useState(false);
  const [showHelp, setShowHelp] = useState(false);
  const [inviteCode, setInviteCode] = useState<string | null>(null);
  const [inviteMemberName, setInviteMemberName] = useState("convidado");
  const [sendError, setSendError] = useState<string | null>(null);
  const [isListening, setIsListening] = useState(false);
  const fileRef = useRef<HTMLInputElement>(null);
  const recognitionRef = useRef<any>(null);

  const conversationsQuery = useQuery({
    queryKey: ["chat-conversations", user?.id],
    queryFn: () => getChatConversations(),
    enabled: !!user,
    staleTime: 60_000,
    refetchOnWindowFocus: true,
  });
  const conversations = conversationsQuery.data ?? [];
  useEffect(() => {
    if (conversationId === null && conversations.length > 0) setConversationId(conversations[0].id);
  }, [conversationId, conversations]);

  const activeId = forceNewConversation ? null : conversationId ?? conversations[0]?.id ?? null;
  const historyQuery = useQuery({
    queryKey: ["chat-history", user?.id, activeId],
    queryFn: () => getChatHistory({ conversationId: activeId as number }),
    enabled: !!user && activeId !== null,
    staleTime: 60_000,
    refetchInterval: (query) => (query.state.data as any)?.status === "processing" ? 2000 : false,
    refetchOnWindowFocus: true,
  });
  const history = historyQuery.data?.messages ?? [];
  useEffect(() => {
    if (historyQuery.data?.status === "idle" && history.length > 0) {
      queryClient.invalidateQueries({ queryKey: ["finance-overview", user?.id] });
    }
  }, [historyQuery.data?.status, history.length, queryClient, user?.id]);
  const financeQuery = useQuery({ queryKey: ["finance-overview", user?.id], queryFn: () => getFinanceOverview(), enabled: !!user, refetchOnWindowFocus: true, staleTime: 60_000 });
  const finance = financeQuery.data;

  const sendMutation = useMutation({
    mutationFn: async ({ text, attachment }: { text: string; attachment?: File | null }) => {
      let attachments: { storageFilename: string; contentType: string }[] | undefined;
      if (attachment) {
        const uploaded = await postChatUpload({ filename: attachment.name, contentType: attachment.type, sizeBytes: attachment.size });
        const put = await fetch(uploaded.presignedUrl, { method: "PUT", headers: { "Content-Type": attachment.type }, body: attachment });
        if (!put.ok) throw new Error("Não consegui enviar o arquivo. Tente novamente.");
        attachments = [{ storageFilename: uploaded.storageFilename, contentType: attachment.type }];
      }
      return postChatSend({ text, conversationId: activeId ?? undefined, newConversation: forceNewConversation || undefined, attachments });
    },
    onSuccess: (result) => {
      setConversationId(result.conversationId);
      setForceNewConversation(false);
      setMessage("");
      setFile(null);
      setSendError(null);
      queryClient.invalidateQueries({ queryKey: ["chat-conversations", user?.id] });
      queryClient.invalidateQueries({ queryKey: ["chat-history", user?.id, result.conversationId] });
    },
    onError: (error) => setSendError(error instanceof Error ? error.message : "Não foi possível enviar."),
  });

  const inviteMutation = useMutation({
    mutationFn: (memberName: string) => postFinanceInvite({ memberName }),
    onSuccess: (result) => { setInviteMemberName(result.memberName); setInviteCode(result.code); },
  });

  const sendMessage = (event: React.FormEvent) => {
    event.preventDefault();
    const text = message.trim() || (file ? "Analise este comprovante, extraia os dados e me pergunte antes de registrar se alguma informação não estiver clara." : "");
    if (!text || sendMutation.isPending) return;
    sendMutation.mutate({ text, attachment: file });
  };

  useEffect(() => () => { recognitionRef.current?.stop?.(); }, []);

  const toggleVoiceInput = () => {
    const SpeechRecognitionAPI = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
    if (!SpeechRecognitionAPI) {
      setSendError("O reconhecimento de voz não está disponível neste navegador. Você pode usar o microfone do teclado do celular.");
      return;
    }
    if (isListening) {
      recognitionRef.current?.stop?.();
      setIsListening(false);
      return;
    }
    setSendError(null);
    const recognition = new SpeechRecognitionAPI();
    recognition.lang = "pt-BR";
    recognition.continuous = false;
    recognition.interimResults = false;
    recognition.onresult = (event: any) => {
      const transcript = Array.from(event.results as any[])
        .map((result: any) => result?.[0]?.transcript ?? "")
        .join(" ")
        .trim();
      if (transcript) setMessage((previous) => [previous, transcript].filter(Boolean).join(" "));
    };
    recognition.onerror = (event: any) => {
      setSendError(event.error === "not-allowed"
        ? "Permita o acesso ao microfone nas configurações do navegador."
        : "Não consegui entender o áudio. Tente falar novamente.");
      setIsListening(false);
    };
    recognition.onend = () => setIsListening(false);
    recognitionRef.current = recognition;
    try {
      recognition.start();
      setIsListening(true);
    } catch {
      setIsListening(false);
      setSendError("Não foi possível iniciar o microfone. Tente novamente.");
    }
  };

  const navItems = [
    { id: "chat" as Tab, label: "Assistente", icon: MessageCircle },
    { id: "overview" as Tab, label: "Visão geral", icon: BarChart3 },
    { id: "commitments" as Tab, label: "Compromissos", icon: CreditCard },
  ];

  return (
    <><title>Nosso Financeiro</title><meta name="description" content="Seu espaço para organizar finanças pessoais e compartilhadas."/><meta name="theme-color" content="#155e75"/><meta name="apple-mobile-web-app-capable" content="yes"/><meta name="apple-mobile-web-app-title" content="Nosso Financeiro"/><link rel="manifest" href="/manifest.json"/><link rel="apple-touch-icon" href="/_cdn/static/43dfef45-817a-4351-b1b4-613406d1091f.png"/><main className={styles.appShell}>
      <aside className={styles.sidebar}>
        <div className={styles.brand}><div className={styles.brandMark}><Wallet size={19} /></div><div><strong>nosso financeiro</strong><span>Seu espaço financeiro</span></div></div>
        <div className={styles.familyCard}>
          <div className={styles.avatarStack}><span>{(user?.displayName ?? "U").slice(0,1).toUpperCase()}</span></div>
          <div><strong>Meu espaço financeiro</strong><small>Área privada</small></div>
          <Badge variant="success">Ativo</Badge>
        </div>
        <nav className={styles.nav} aria-label="Navegação principal">
          <small className={styles.navLabel}>MENU</small>
          {navItems.map((item) => <button key={item.id} className={`${styles.navItem} ${tab === item.id ? styles.navActive : ""}`} onClick={() => setTab(item.id)}><item.icon size={18} /><span>{item.label}</span>{item.id === "chat" && <i />}</button>)}
        </nav>
        <div className={styles.sidebarBottom}>
          <div className={styles.goalMini}><div className={styles.goalIcon}><PiggyBank size={18} /></div><div className={styles.goalText}><strong>Reserva de emergência</strong><span>Meta cadastrada</span><div className={styles.progress}><i /></div><small>Saldo inicial: R$ 0,00</small></div></div>
          <button className={styles.helpLink} onClick={() => setShowHelp(true)}><CircleHelp size={17} /> Como usar o assistente</button>
          <div className={styles.userProfile}><div className={styles.userAvatar}>{(user?.displayName ?? "U").slice(0,1).toUpperCase()}</div><div><strong>{user?.displayName ?? "Usuário"}</strong><small>Perfil familiar</small></div><button aria-label="Opções do perfil" onClick={() => setShowProfile(!showProfile)}><MoreHorizontal size={19}/></button></div>
          {showProfile && <div className={styles.profileMenu}><button onClick={() => logout()}><LogOut size={14}/> Sair da conta</button></div>}
        </div>
      </aside>

      <section className={styles.mainArea}>
        <header className={styles.topbar}>
          <div className={styles.mobileBrand}><div className={styles.brandMark}><Wallet size={17}/></div><strong>nosso financeiro</strong></div>
          <div className={styles.breadcrumb}><span>Meu espaço</span><span>/</span><strong>{navItems.find((n) => n.id === tab)?.label}</strong></div>
          <div className={styles.topActions}>
            {tab === "chat" && <Button size="sm" variant="outline" onClick={() => { setConversationId(null); setForceNewConversation(true); }}><MessageCircle size={14}/> Nova conversa</Button>}
            <Button size="sm" variant="outline" onClick={() => { const name = window.prompt("Qual o nome de quem você deseja convidar?"); if (name?.trim()) inviteMutation.mutate(name.trim()); }} disabled={inviteMutation.isPending}><Users size={14}/> {inviteMutation.isPending ? "Criando..." : "Convidar alguém"}</Button>
            <span className={styles.secure}><ShieldCheck size={15}/> Ambiente privado</span>
            <button className={styles.logoutButton} onClick={() => logout()} aria-label="Desconectar da conta" title="Desconectar da conta"><LogOut size={15}/><span>Sair</span></button>
            <button aria-label="Sair da conta" title="Sair da conta" className={styles.logoutButton} onClick={() => logout()}><LogOut size={16}/><span>Sair</span></button>
            <div className={styles.topAvatar}>{(user?.displayName ?? "U").slice(0,1).toUpperCase()}</div>
          </div>
        </header>
        <nav className={styles.mobileNav} aria-label="Navegação principal">{navItems.map((item) => <button key={item.id} className={tab === item.id ? styles.mobileNavActive : ""} onClick={() => setTab(item.id)}><item.icon size={16}/>{item.label}</button>)}</nav>

        {tab === "chat" && <div className={styles.chatPage}>
          <div className={styles.chatHeading}><div><div className={styles.eyebrow}><Sparkles size={14}/> SEU ASSISTENTE FINANCEIRO</div><h1>Vamos organizar<br className={styles.mobileBreak}/> o dinheiro?</h1><p>Me conte o que entrou ou saiu. Eu ajudo a deixar tudo em ordem.</p></div><div className={styles.onlinePill}><i/> Assistente disponível</div></div>
          <div className={styles.chatCard}>
            <div className={styles.chatCardHeader}><div className={styles.assistantIdentity}><div className={styles.assistantAvatar}><Sparkles size={19}/></div><div><strong>Assistente financeiro</strong><small>Organização financeira</small></div></div><span className={styles.chatHeaderSecure}><ShieldCheck size={14}/> Conversa privada</span></div>
            <div className={styles.chatMessages}>
              <div className={styles.dayDivider}><span>{history.length ? "CONVERSA" : "COMECE POR AQUI"}</span></div>
              {history.length === 0 && <div className={styles.messageRow}><div className={styles.miniAvatar}><Sparkles size={13}/></div><div className={styles.messageBubble}><p>Oi! 🌿 Sou o assistente financeiro de vocês. Pode me contar os gastos e recebimentos do jeito que falaria normalmente.\n\nExemplo: “Gastei R$ 85 no mercado no Pix.”</p><div className={styles.messageMeta}><time>Agora</time></div></div></div>}
              {history.map((item) => <div key={item.id} className={`${styles.messageRow} ${item.sender === "user" ? styles.userRow : ""}`}>
                {item.sender !== "user" && <div className={styles.miniAvatar}><Sparkles size={13}/></div>}
                <div className={`${styles.messageBubble} ${item.sender === "user" ? styles.userBubble : ""}`}>
                  <p>{item.text}</p>
                  {item.attachments?.map((attachment, i) => attachment.type === "image"
                    ? <a key={i} href={attachment.url} target="_blank" rel="noreferrer"><img src={attachment.url} alt="Comprovante enviado" className={styles.chatAttachment}/></a>
                    : <a key={i} href={attachment.url} target="_blank" rel="noreferrer" className={styles.pdfAttachment}><FileText size={15}/> Abrir PDF</a>)}
                  <div className={styles.messageMeta}><time>{timeLabel(item.createdAt)}</time>{item.sender === "user" && <Check size={13}/>}</div>
                </div>
              </div>)}
              {historyQuery.data?.status === "processing" && <div className={styles.typing}><span/><span/><span/> Assistente está pensando...</div>}
              {historyQuery.isError && <div className={styles.previewNotice}><CircleHelp size={15}/><span>Não foi possível carregar a conversa. Atualize a página para tentar novamente.</span></div>}
              {sendError && <div className={styles.sendError}>{sendError}</div>}
              <div className={styles.previewNotice}><ShieldCheck size={15}/><span>Seu acesso é individual e protegido.</span></div>
            </div>
            <div className={styles.composerArea}>
              <div className={styles.senderLine}><span>Registrando como</span><span className={styles.personSelect}><span className={styles.personLuana}>{(user?.displayName ?? "U").slice(0,1).toUpperCase()}</span>{user?.displayName ?? "Usuário"} <ShieldCheck size={12}/></span><span className={styles.senderHint}>Identificação vinculada ao seu acesso</span></div>
              {file && <div className={styles.filePreview}><Paperclip size={14}/><span>{file.name}</span><button type="button" onClick={() => setFile(null)} aria-label="Remover arquivo"><X size={14}/></button></div>}
              <form className={styles.composer} onSubmit={sendMessage}>
                <input ref={fileRef} type="file" accept="image/jpeg,image/png,image/webp,application/pdf" hidden onChange={(e) => { const selected = e.target.files?.[0]; if (selected && selected.size <= 10 * 1024 * 1024) setFile(selected); else if (selected) setSendError("O arquivo precisa ter até 10 MB."); e.currentTarget.value = ""; }}/>
                <button type="button" className={styles.attachButton} aria-label="Anexar comprovante" title="Anexar imagem ou PDF" onClick={() => fileRef.current?.click()}><Paperclip size={19}/></button>
                <Input value={message} onChange={(e) => setMessage(e.target.value)} placeholder="Ex.: Gastei R$ 85 no mercado no Pix..." aria-label="Escreva um lançamento" disabled={sendMutation.isPending}/>
                <button type="button" className={`${styles.voiceButton} ${isListening ? styles.voiceButtonActive : ""}`} aria-label={isListening ? "Parar de ouvir" : "Falar lançamento"} aria-pressed={isListening} title={isListening ? "Toque para encerrar" : "Falar lançamento"} onClick={toggleVoiceInput}>{isListening ? <MicOff size={19}/> : <Mic size={19}/>}</button>
                <button type="button" className={styles.photoButton} aria-label="Adicionar foto" onClick={() => fileRef.current?.click()}><ImagePlus size={19}/></button>
                <Button type="submit" size="icon" disabled={(!message.trim() && !file) || sendMutation.isPending} aria-label="Enviar mensagem"><Send size={17}/></Button>
              </form>
              <div className={styles.composerFoot}><span>{isListening ? "Ouvindo... fale o lançamento." : "Digite ou toque no microfone para falar."}</span><span>Imagens e PDFs até 10 MB</span></div>
            </div>
          </div>
          <div className={styles.quickActions}><span>ATALHOS</span><button onClick={() => setMessage("Recebi R$ ")}><ArrowDownLeft size={15}/> Registrar entrada</button><button onClick={() => setMessage("Gastei R$ ")}><ArrowUpRight size={15}/> Registrar despesa</button><button onClick={() => setTab("overview")}><BarChart3 size={15}/> Ver resumo</button></div>
        </div>}

        {tab === "overview" && <div className={styles.contentPage}><div className={styles.pageTitle}><div><div className={styles.eyebrow}>ACOMPANHAMENTO</div><h1>Visão geral</h1><p>O panorama financeiro deste espaço, em um só lugar.</p></div><Badge variant="warning">{finance?.month.count ? "Movimentações registradas" : "Aguardando primeiros lançamentos"}</Badge></div><div className={styles.metricGrid}><Metric icon={<ArrowDownLeft/>} label="Entradas do mês" value={money(finance?.month.income ?? 0)} note="Receitas registradas"/><Metric icon={<ArrowUpRight/>} label="Saídas do mês" value={money(finance?.month.expenses ?? 0)} note="Despesas registradas"/><Metric icon={<Wallet/>} label="Saldo do período" value={money(finance?.month.net ?? 0)} note="Entradas menos saídas"/></div><section className={styles.panel}><div className={styles.panelHeader}><div><h2>Minhas contas</h2><p>Saldos iniciais cadastrados neste espaço</p></div><Wallet size={19}/></div>{(finance?.accounts ?? []).length === 0 ? <div className={styles.emptyState}><strong>Nenhuma conta cadastrada ainda</strong><span>Você poderá adicionar suas contas e saldos nesta área.</span></div> : <div className={styles.recurringList}>{finance?.accounts.map((account: any) => <div className={styles.recurringLine} key={account.id}><span>{account.name} · {account.ownerName}</span><strong>{money(Number(account.openingBalance))}</strong></div>)}</div>}</section><div className={styles.overviewGrid}><section className={styles.panel}><div className={styles.panelHeader}><div><h2>Movimentações recentes</h2><p>Últimos lançamentos registrados</p></div><CalendarDays size={19}/></div>{(finance?.transactions ?? []).length === 0 ? <div className={styles.emptyState}><div><BarChart3 size={24}/></div><strong>Seu histórico começa aqui</strong><span>Registre a primeira entrada ou despesa pelo assistente.</span><Button onClick={() => setTab("chat")} size="sm">Fazer primeiro lançamento</Button></div> : <div className={styles.transactionList}>{finance?.transactions.slice(0,8).map((tx: any) => <TransactionLine key={tx.id} tx={tx}/>)}</div>}</section><section className={styles.panel}><div className={styles.panelHeader}><div><h2>Reserva de emergência</h2><p>Objetivo familiar</p></div><PiggyBank size={20}/></div><div className={styles.reserveValue}>{money(0)}<small> de uma meta configurada</small></div><div className={styles.progressLarge}><i/></div><div className={styles.reserveFooter}><span>0% da meta</span><span>Meta definida</span></div><div className={styles.reserveNote}>Aporte mensal sujeito à configuração e à confirmação do orçamento.</div></section></div></div>}

        {tab === "commitments" && <div className={styles.contentPage}><div className={styles.pageTitle}><div><div className={styles.eyebrow}>ORGANIZAÇÃO</div><h1>Compromissos</h1><p>Cartões, parcelas e despesas recorrentes já informados.</p></div><Badge variant="success">Dados cadastrados</Badge></div><div className={styles.commitmentGrid}><section className={styles.panel}><div className={styles.panelHeader}><div><h2>Parcelas em andamento</h2><p>Saldo restante informado</p></div><CreditCard size={19}/></div>{(finance?.debts ?? []).map((d: any) => <Commitment key={d.id} title={d.title} owner={d.responsibleName} monthly={Number(d.installmentAmount)} remaining={Number(d.remainingBalance)} installments={`${d.remainingInstallments} parcelas restantes`}/>)}<div className={styles.totalDebt}><span>Total restante</span><strong>{money((finance?.debts ?? []).reduce((s: number,d: any)=>s+Number(d.remainingBalance),0))}</strong><small>Comprometimento mensal: {money((finance?.debts ?? []).reduce((s: number,d: any)=>s+Number(d.installmentAmount),0))}</small></div></section><section className={styles.panel}><div className={styles.panelHeader}><div><h2>Cartões cadastrados</h2><p>Limites informados</p></div><Wallet size={19}/></div>{(finance?.cards ?? []).map((c: any) => <CardLine key={c.id} name={c.name} limit={Number(c.creditLimit)} due={`Vence dia ${String(c.dueDay).padStart(2,"0")}`}/>)}<div className={styles.cardTotal}><span>Limite total cadastrado</span><strong>{money((finance?.cards ?? []).reduce((s: number,c: any)=>s+Number(c.creditLimit),0))}</strong><small>Fechamentos ainda não informados</small></div></section></div><section className={styles.panel}><div className={styles.panelHeader}><div><h2>Despesas familiares recorrentes</h2><p>Valores mensais que vocês informaram</p></div><Home size={19}/></div><div className={styles.recurringList}>{(finance?.recurring ?? []).map((r: any) => <Recurring key={r.id} label={r.name} value={Number(r.amount)}/>)}</div><div className={styles.recurringTotal}><span>Total mensal informado</span><strong>{money((finance?.recurring ?? []).reduce((s: number,r: any)=>s+Number(r.amount),0))}</strong></div><p className={styles.missingNote}>Ainda faltam energia, gás, despesas pessoais e vencimento da moradia. Os valores acima são compromissos informados, não pagamentos confirmados.</p></section></div>}

        <footer className={styles.footer}><span>Nosso Financeiro</span><span><ShieldCheck size={13}/> Seus dados são privados</span></footer>
      </section>
      {showHelp && <div className={styles.modalBackdrop} onClick={() => setShowHelp(false)}><div className={styles.helpModal} onClick={(e) => e.stopPropagation()}><button className={styles.closeModal} onClick={() => setShowHelp(false)}><X size={18}/></button><div className={styles.assistantAvatar}><Sparkles size={19}/></div><h2>Fale comigo do seu jeito</h2><p>Você pode escrever ou anexar comprovantes em imagem e PDF. Eu identifico valor, categoria, responsável e forma de pagamento. Se faltar alguma informação, pergunto antes de registrar.</p><ul><li>“Gastei 60 reais na farmácia no Pix.”</li><li>“Recebi 400 reais de atendimento.”</li><li>“Paguei a conta de água.”</li></ul><Button onClick={() => setShowHelp(false)}>Entendi</Button></div></div>}
      {inviteCode && <div className={styles.modalBackdrop} onClick={() => setInviteCode(null)}><div className={styles.helpModal} onClick={(e) => e.stopPropagation()}><button className={styles.closeModal} onClick={() => setInviteCode(null)}><X size={18}/></button><div className={styles.assistantAvatar}><Users size={19}/></div><h2>Convite para {inviteMemberName}</h2><p>Compartilhe este código para que essa pessoa crie o próprio acesso e entre no seu espaço financeiro. O convite vale por 7 dias e só pode ser usado uma vez.</p><div className={styles.inviteCode}>{inviteCode}</div><Button onClick={() => navigator.clipboard.writeText(inviteCode)}><Copy size={15}/> Copiar código</Button></div></div>}
    </main></>
  );
}

function Metric({ icon, label, value, note }: { icon: React.ReactNode; label: string; value: string; note: string }) { return <div className={styles.metric}><div className={styles.metricIcon}>{icon}</div><span>{label}</span><strong>{value}</strong><small>{note}</small></div>; }
function Commitment({ title, owner, monthly, remaining, installments }: { title: string; owner: string; monthly: number; remaining: number; installments: string }) { return <div className={styles.commitment}><div className={styles.commitmentIcon}><CreditCard size={18}/></div><div className={styles.commitmentInfo}><strong>{title}</strong><span>{owner} · {installments}</span><small>{money(monthly)} / mês</small></div><strong className={styles.commitmentAmount}>{money(remaining)}</strong></div>; }
function CardLine({ name, limit, due }: { name: string; limit: number; due: string }) { return <div className={styles.cardLine}><div className={styles.cardChip}><CreditCard size={16}/></div><div><strong>{name}</strong><small>{due}</small></div><span>{money(limit)}</span></div>; }
function Recurring({ label, value }: { label: string; value: number }) { return <div className={styles.recurringLine}><span>{label}</span><strong>{money(value)}</strong></div>; }
function TransactionLine({ tx }: { tx: any }) { const incoming = tx.transactionType === "income"; const label = tx.transactionType === "transfer" ? "Transferência" : incoming ? "Entrada" : "Despesa"; return <div className={styles.transactionLine}><div className={`${styles.transactionIcon} ${incoming ? styles.incomeIcon : ""}`}>{incoming ? <ArrowDownLeft size={16}/> : <ArrowUpRight size={16}/>}</div><div className={styles.transactionInfo}><strong>{tx.description}</strong><small>{tx.category} · {tx.personScope.replaceAll("_", " ")}</small></div><div className={styles.transactionAmount}><strong>{incoming ? "+" : tx.transactionType === "transfer" ? "" : "−"}{money(Number(tx.amount))}</strong><small>{label}</small></div></div>; }