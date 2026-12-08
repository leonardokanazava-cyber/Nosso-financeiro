import { db } from "../../helpers/db";
import { sql } from "kysely";
import { schema } from "./register_with_password_POST.schema";
import { randomBytes, createHash } from "crypto";
import {
  setServerSession,
  SessionExpirationSeconds,
} from "../../helpers/getSetServerSession";
import { generatePasswordHash } from "../../helpers/generatePasswordHash";
import superjson from "superjson";

export async function handle(request: Request) {
  try {
    const json = superjson.parse(await request.text());
    const { email: rawEmail, password, displayName, inviteCode } = schema.parse(json);
    const email = rawEmail.trim().toLowerCase();
    const normalizedInviteCode = (inviteCode ?? "").trim();
    const codeHash = normalizedInviteCode
      ? createHash("sha256").update(normalizedInviteCode).digest("hex")
      : null;

    const existingUser = await db.selectFrom("users").select("id")
      .where(sql`LOWER(email)`, "=", email).limit(1).execute();
    if (existingUser.length > 0) {
      return new Response(superjson.stringify({ message: "Este e-mail já está cadastrado. Faça login." }), {
        status: 409, headers: { "Content-Type": "application/json" },
      });
    }

    const passwordHash = await generatePasswordHash(password);
    const newUser = await db.transaction().execute(async (trx) => {
      let invite: any = null;
      if (codeHash) {
        invite = await trx.selectFrom("financeInvites").selectAll()
          .where("codeHash", "=", codeHash).where("usedAt", "is", null)
          .where("expiresAt", ">", new Date()).forUpdate().limit(1).executeTakeFirst();
        if (!invite) throw new Error("Código de convite inválido, expirado ou já utilizado. Confira o código ou deixe o campo vazio para criar um espaço novo.");
      }

      const user = await trx.insertInto("users")
        .values({ email, displayName: displayName.trim(), role: "user" })
        .returning(["id", "email", "displayName", "createdAt"]).executeTakeFirstOrThrow();
      await trx.insertInto("userPasswords").values({ userId: user.id, passwordHash }).execute();

      if (invite) {
        await trx.insertInto("financeMembers").values({
          householdId: invite.householdId, userId: user.id, memberName: displayName.trim(),
        }).execute();
        const consumed = await trx.updateTable("financeInvites")
          .set({ usedAt: new Date(), usedByUserId: user.id })
          .where("id", "=", invite.id).where("usedAt", "is", null)
          .returning("id").executeTakeFirst();
        if (!consumed) throw new Error("Este convite acabou de ser utilizado. Peça um novo código.");
      } else {
        const household = await trx.insertInto("financeHouseholds")
          .values({ name: `Finanças de ${displayName.trim()}` })
          .returning("id").executeTakeFirstOrThrow();
        await trx.insertInto("financeMembers").values({
          householdId: household.id, userId: user.id, memberName: displayName.trim(),
        }).execute();
      }
      return user;
    });

    const sessionId = randomBytes(32).toString("hex");
    const now = new Date();
    const expiresAt = new Date(now.getTime() + SessionExpirationSeconds * 1000);
    await db.insertInto("sessions").values({
      id: sessionId, userId: newUser.id, createdAt: now, lastAccessed: now, expiresAt,
    }).execute();

    const response = new Response(superjson.stringify({
      user: { ...newUser, role: "user" as const },
    }), { headers: { "Content-Type": "application/json" } });
    await setServerSession(response, {
      id: sessionId, createdAt: now.getTime(), lastAccessed: now.getTime(),
    });
    return response;
  } catch (error: unknown) {
    if ((error as { code?: string } | null)?.code === "23505") {
      return new Response(superjson.stringify({ message: "Este e-mail já está cadastrado. Faça login." }), {
        status: 409, headers: { "Content-Type": "application/json" },
      });
    }
    console.error("Registration error:", error);
    const errorMessage = error instanceof Error ? error.message : "Não foi possível criar sua conta.";
    return new Response(superjson.stringify({ message: errorMessage }), {
      status: 400, headers: { "Content-Type": "application/json" },
    });
  }
}