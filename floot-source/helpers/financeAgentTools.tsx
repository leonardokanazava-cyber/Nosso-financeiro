import { sql } from "./agentSql";

type FinanceArgs = {
  amount?: number; description?: string; category?: string;
  transaction_type?: "income" | "expense" | "transfer";
  scope?: "personal" | "professional" | "family";
  payment_method?: string | null; account_name?: string | null; card_name?: string | null;
  transaction_date?: string | null; installments?: number | null;
};

async function getHouseholdForConversation(conversationId: number) {
  const conversations = await sql<{ principal_kind: string | null; principal_key: string | null }[]>`
    SELECT principal_kind, principal_key FROM agent_conversations WHERE id = ${conversationId} LIMIT 1`;
  const row = conversations[0];
  if (row?.principal_kind !== "user" || !row.principal_key || !/^\d+$/.test(row.principal_key)) throw new Error("Esta conversa não está vinculada a um usuário autenticado.");
  const userId = Number(row.principal_key);
  const members = await sql<{ household_id: number; member_name: string }[]>`
    SELECT household_id, member_name FROM finance_members WHERE user_id = ${userId} LIMIT 1`;
  if (!members[0]) throw new Error("Seu acesso ainda não está vinculado ao controle financeiro da família.");
  return { userId, householdId: Number(members[0].household_id), memberName: members[0].member_name };
}

function personScope(memberName: string, scope: FinanceArgs["scope"]) {
  if (scope === "family") return "familiar";
  const person = memberName.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/[^a-z0-9]+/g, "_").replace(/^_+|_+$/g, "").slice(0, 32) || "membro";
  return `${person}_${scope === "professional" ? "profissional" : "pessoal"}`;
}

export async function executeFinanceAgentTool(name: string, args: FinanceArgs, conversationId: number, callId: string): Promise<string> {
  const { userId, householdId, memberName } = await getHouseholdForConversation(conversationId);
  if (name === "record_financial_transaction") {
    const amount = Number(args.amount);
    const description = String(args.description ?? "").trim().slice(0, 180);
    const category = String(args.category ?? "").trim().slice(0, 80);
    const type = args.transaction_type;
    const scope = args.scope;
    if (!Number.isFinite(amount) || amount <= 0 || amount > 100000000) throw new Error("Valor inválido. Não registrei o lançamento.");
    if (!description || !category || (type !== "income" && type !== "expense" && type !== "transfer")) throw new Error("Faltam dados essenciais para registrar. Pergunte ao usuário.");
    if (scope !== "personal" && scope !== "professional" && scope !== "family") throw new Error("Não foi possível identificar se o lançamento é pessoal, profissional ou familiar.");
    const date = args.transaction_date || new Intl.DateTimeFormat("en-CA", { timeZone: "America/Sao_Paulo" }).format(new Date());
    if (!/^\d{4}-\d{2}-\d{2}$/.test(date) || Number.isNaN(Date.parse(`${date}T12:00:00Z`))) throw new Error("Data inválida. Não registrei o lançamento.");
    const dedupeKey = `conversation-${conversationId}-tool-${callId}`;
    const inserted = await sql<{ id: string; transaction_date: string }[]>`
      INSERT INTO finance_transactions (household_id, created_by_user_id, person_scope, transaction_type, amount, description, category, payment_method, account_name, card_name, transaction_date, installments, dedupe_key)
      VALUES (${householdId}, ${userId}, ${personScope(memberName, scope)}, ${type}, ${amount}, ${description}, ${category}, ${args.payment_method ?? null}, ${args.account_name ?? null}, ${args.card_name ?? null}, ${date}, ${args.installments ?? null}, ${dedupeKey})
      ON CONFLICT (household_id, dedupe_key) WHERE dedupe_key IS NOT NULL DO NOTHING RETURNING id, transaction_date`;
    if (!inserted[0]) return "Este lançamento já havia sido registrado; não criei uma duplicata.";
    return JSON.stringify({ status: "registered", id: inserted[0].id, amount, type, description, category, person: memberName, scope, date: inserted[0].transaction_date, payment_method: args.payment_method ?? null, account: args.account_name ?? null, card: args.card_name ?? null });
  }
  if (name === "get_financial_summary") {
    const totals = await sql<any[]>`SELECT COALESCE(SUM(amount) FILTER (WHERE transaction_type='income' AND date_trunc('month',transaction_date)=date_trunc('month',CURRENT_DATE)),0) AS income, COALESCE(SUM(amount) FILTER (WHERE transaction_type='expense' AND date_trunc('month',transaction_date)=date_trunc('month',CURRENT_DATE)),0) AS expenses, COUNT(*) FILTER (WHERE date_trunc('month',transaction_date)=date_trunc('month',CURRENT_DATE)) AS count FROM finance_transactions WHERE household_id=${householdId}`;
    const recent = await sql<any[]>`SELECT transaction_date,transaction_type,amount,description,category,person_scope,payment_method FROM finance_transactions WHERE household_id=${householdId} ORDER BY transaction_date DESC,id DESC LIMIT 12`;
    const debts = await sql<any[]>`SELECT title,responsible_name,remaining_balance,installment_amount,remaining_installments FROM finance_debts WHERE household_id=${householdId} ORDER BY id`;
    const recurring = await sql<any[]>`SELECT name,amount,category FROM finance_recurring_expenses WHERE household_id=${householdId} ORDER BY id`;
    return JSON.stringify({ month: totals[0], recent, debts, recurring, note: "Rendas cadastradas são estimativas informadas, não receitas efetivamente recebidas. Despesas recorrentes são compromissos informados, não pagamentos confirmados." });
  }
  if (name === "get_financial_commitments") {
    const cards = await sql<any[]>`SELECT owner_name,name,institution,credit_limit,due_day,closing_day FROM finance_cards WHERE household_id=${householdId} ORDER BY id`;
    const debts = await sql<any[]>`SELECT title,responsible_name,original_amount,installment_amount,remaining_installments,remaining_balance,category FROM finance_debts WHERE household_id=${householdId} ORDER BY id`;
    const recurring = await sql<any[]>`SELECT name,amount,category,due_day FROM finance_recurring_expenses WHERE household_id=${householdId} ORDER BY id`;
    const incomes = await sql<any[]>`SELECT person_name,minimum_amount,maximum_amount,receive_by_day FROM finance_income_profiles WHERE household_id=${householdId} ORDER BY id`;
    const householdRows = await sql<any[]>`SELECT name FROM finance_households WHERE id=${householdId} LIMIT 1`;
    return JSON.stringify({ cards, debts, recurring, incomes, household: householdRows[0]?.name ?? "Espaço financeiro" });
  }
  return "Ferramenta financeira não reconhecida.";
}