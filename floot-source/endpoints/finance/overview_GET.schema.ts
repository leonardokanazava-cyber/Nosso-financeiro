import superjson from "superjson";

export type OutputType = {
  householdName: string;
  month: { income: number; expenses: number; net: number; count: number };
  accounts: any[];
  transactions: any[];
  cards: any[];
  debts: any[];
  recurring: any[];
  incomes: any[];
};

export const getFinanceOverview = async (init?: RequestInit): Promise<OutputType> => {
  const result = await fetch("/_api/finance/overview", { method: "GET", ...init });
  if (!result.ok) throw new Error(superjson.parse<{ error: string }>(await result.text()).error);
  return superjson.parse<OutputType>(await result.text());
};