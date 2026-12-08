import { z } from "zod";
import superjson from "superjson";

export const schema = z.object({ memberName: z.string().trim().min(1, "Informe o nome de quem será convidado.").max(80) });
export type OutputType = { code: string; expiresAt: Date; memberName: string };

export const postFinanceInvite = async (body: z.infer<typeof schema>, init?: RequestInit): Promise<OutputType> => {
  const validatedInput = schema.parse(body);
  const result = await fetch("/_api/finance/invite", {
    method: "POST", body: superjson.stringify(validatedInput),
    headers: { "Content-Type": "application/json" }, ...init,
  });
  if (!result.ok) throw new Error(superjson.parse<{ error: string }>(await result.text()).error);
  return superjson.parse<OutputType>(await result.text());
};