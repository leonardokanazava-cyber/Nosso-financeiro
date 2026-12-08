import { z } from "zod";
import superjson from "superjson";
import crypto from "crypto";
import { upload } from "@floot/storage";
import { getServerUserSession } from "../../helpers/getServerUserSession";

const schema = z.object({
  filename: z.string().min(1).max(120),
  contentType: z.string().min(1).max(100),
  sizeBytes: z.number().int().positive().max(10 * 1024 * 1024),
});

export async function handle(request: Request): Promise<Response> {
  try {
    const session = await getServerUserSession(request);
    const userId = String((session.user as { id?: string | number }).id ?? "");
    if (!userId) throw new Error("Faça login novamente para gravar um áudio.");
    const input = schema.parse(superjson.parse(await request.text()));
    const allowed = ["audio/webm", "audio/mp4", "audio/ogg", "audio/wav", "audio/mpeg", "audio/aac"];
    const contentType = input.contentType.split(";")[0].trim();
    if (!allowed.includes(contentType)) throw new Error("Formato de áudio não compatível com este aparelho.");
    const userHash = crypto.createHash("sha256").update(userId).digest("hex").slice(0, 16);
    const filename = `chat/audio/${userHash}/${Date.now()}_voice.${contentType === "audio/mp4" ? "m4a" : contentType === "audio/webm" ? "webm" : "audio"}`;
    const result = await upload({ visibility: "private", filename, contentType, sizeBytes: input.sizeBytes, expiresInSeconds: 3600 });
    if (!result.ok) throw new Error("Não consegui preparar o envio do áudio.");
    return new Response(superjson.stringify({ presignedUrl: result.presignedUrl, storageFilename: filename }));
  } catch (error) {
    return new Response(superjson.stringify({ error: error instanceof Error ? error.message : "Falha ao preparar o áudio." }), { status: 400 });
  }
}