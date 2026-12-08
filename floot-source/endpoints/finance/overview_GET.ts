import superjson from "superjson";
import { db } from "../../helpers/db";
import { getServerUserSession } from "../../helpers/getServerUserSession";
import type { OutputType } from "./overview_GET.schema";

export async function handle(request: Request): Promise<Response> {
  try {
    const session = await getServerUserSession(request);
    const membership = await db.selectFrom("financeMembers").select(["householdId"]).where("userId", "=", session.user.id).limit(1).executeTakeFirst();
    if (!membership) return new Response(superjson.stringify({ error: "Usuário não vinculado ao controle familiar." }), { status: 403 });
    const householdId = membership.householdId;
    // Load independent dashboard sections concurrently instead of serially.
    const [transactions, accounts, cards, debts, recurring, incomes, household] = await Promise.all([
      db.selectFrom("financeTransactions").selectAll().where("householdId", "=", householdId).orderBy("transactionDate", "desc").orderBy("id", "desc").limit(100).execute(),
      db.selectFrom("financeAccounts").selectAll().where("householdId", "=", householdId).orderBy("id").execute(),
      db.selectFrom("financeCards").selectAll().where("householdId", "=", householdId).orderBy("id").execute(),
      db.selectFrom("financeDebts").selectAll().where("householdId", "=", householdId).orderBy("id").execute(),
      db.selectFrom("financeRecurringExpenses").selectAll().where("householdId", "=", householdId).orderBy("id").execute(),
      db.selectFrom("financeIncomeProfiles").selectAll().where("householdId", "=", householdId).orderBy("id").execute(),
      db.selectFrom("financeHouseholds").select(["id", "name"]).where("id", "=", householdId).executeTakeFirst(),
    ]);
    const monthKey = new Intl.DateTimeFormat("en-CA", { timeZone: "America/Sao_Paulo", year: "numeric", month: "2-digit" }).format(new Date()).slice(0, 7);
    const monthRows = transactions.filter((t) => {
      const dateValue = t.transactionDate instanceof Date ? t.transactionDate.toISOString().slice(0, 7) : String(t.transactionDate).slice(0, 7);
      return dateValue === monthKey;
    });
    const income = monthRows.filter((t) => t.transactionType === "income").reduce((s, t) => s + Number(t.amount), 0);
    const expenses = monthRows.filter((t) => t.transactionType === "expense").reduce((s, t) => s + Number(t.amount), 0);
    const output: OutputType = {
      month: { income, expenses, net: income - expenses, count: monthRows.length },
      householdName: household?.name ?? "Meu espaço financeiro", accounts, transactions, cards, debts, recurring, incomes,
    };
    return new Response(superjson.stringify(output));
  } catch (error) {
    return new Response(superjson.stringify({ error: error instanceof Error ? error.message : "Não foi possível carregar os dados financeiros." }), { status: 400 });
  }
}