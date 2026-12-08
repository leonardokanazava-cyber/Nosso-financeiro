import { z } from "zod";
import superjson from "superjson";

export const schema = z.object({
  storageFilename: z.string().min(1).max(500),
  contentType: z.string().min(1).max(100),
});
export type InputType = z.infer<typeof schema>;
export type OutputType = { transcript: string };

export const postChatTranscribe = async (body: InputType, init?: RequestInit): Promise<OutputType> => {
  const result = await fetch("/_api/chat/transcribe", {
    method: "POST",
    body: superjson.stringify(body),
    headers: { "Content-Type": "application/json" },
    ...init,
  });
  if (!result.ok) {
    let message = "Não foi possível transcrever o áudio.";
    try { message = superjson.parse<{error:string}>(await result.text()).error || message; } catch {}
    throw new Error(message);
  }
  return superjson.parse<OutputType>(await result.text());
};