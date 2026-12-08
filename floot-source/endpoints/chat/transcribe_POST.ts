import { schema, OutputType } from "./transcribe_POST.schema";
import superjson from "superjson";
import crypto from "crypto";
import { getServerUserSession } from "../../helpers/getServerUserSession";
import { flootAi } from "@floot/ai";
import { getUrl } from "@floot/storage";

export async function handle(request: Request): Promise<Response> {
  try {
    const session = await getServerUserSession(request);
    const userId = String((session.user as { id?: string | number }).id ?? "");
    if (!userId) throw new Error("Faça login novamente para transcrever o áudio.");
    const input = schema.parse(superjson.parse(await request.text()));
    const file = await getUrl({ visibility: "private", filename: input.storageFilename, expiresInSeconds: 3600 });
    if (!file.ok) throw new Error(file.error.message || "Não consegui acessar o áudio enviado.");
    const mimeType = input.contentType.split(";")[0].trim() || "audio/mp4";
    const result = await flootAi.transcribe({
      model: "gemini-3.5-transcribe",
      input: [{ type: "audio", uri: file.url, mime_type: mimeType }],
      generation_config: { transcription_config: { mode: "smart", language_codes: ["pt-BR"] } },
    });
    const transcript = (result.output_text || "").trim();
    if (!transcript) throw new Error("Não consegui identificar fala nesse áudio. Tente gravar novamente.");
    const output: OutputType = { transcript };
    return new Response(superjson.stringify(output satisfies OutputType));
  } catch (error) {
    return new Response(superjson.stringify({ error: error instanceof Error ? error.message : "Falha ao transcrever o áudio." }), { status: 400 });
  }
}
   30