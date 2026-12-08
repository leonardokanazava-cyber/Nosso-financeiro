import { randomBytes, createHash } from "crypto";
import superjson from "superjson";
import { db } from "../../helpers/db";
import { getServerUserSession } from "../../helpers/getServerUserSession";
import { schema, OutputType } from "./invite_POST.schema";

export async function handle(request: Request): Promise<Response> {
  try {
    const session = await getServerUserSession(request);
    const { memberName } = schema.parse(superjson.parse(await request.text()));
    const membership = await db.selectFrom("financeMembers")
      .select("householdId").where("userId", "=", session.user.id).limit(1).executeTakeFirst();
    if (!membership) return new Response(superjson.stringify({ error: "Seu usuário ainda não está vinculado a um espaço financeiro." }), { status: 400 });

    const code = randomBytes(18).toString("hex");
    const codeHash = createHash("sha256").update(code).digest("hex");
    const expiresAt = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000);
    await db.insertInto("financeInvites").values({
      householdId: membership.householdId,
      codeHash,
      memberName: memberName.trim(),
      createdByUserId: session.user.id,
      expiresAt,
    }).execute();

    return new Response(superjson.stringify({ code, expiresAt, memberName: memberName.trim() } satisfies OutputType));
  } catch (error) {
    return new Response(superjson.stringify({ error: error instanceof Error ? error.message : "Não foi possível criar o convite." }), { status: 400 });
  }
}