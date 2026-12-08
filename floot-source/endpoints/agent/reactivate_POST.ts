import { schema, OutputType } from "./reactivate_POST.schema";
import superjson from "superjson";
import { agentCore } from "../../helpers/agentCore";
import { getServerUserSession } from "../../helpers/getServerUserSession";
import { notifyConversation } from "../../helpers/realtimePublish";

export async function handle(request: Request): Promise<Response> {
  try {
    const session = await getServerUserSession(request);
    if (session.user.role !== "admin") {
      return new Response(superjson.stringify({ error: "Only the administrator can reactivate internal agent threads." }), { status: 403 });
    }

    const json = superjson.parse(await request.text());
    const valid = schema.parse(json);

    await agentCore.reactivateStalledAgent(valid.conversationId);

    await notifyConversation(valid.conversationId);
    return new Response(superjson.stringify({ success: true } satisfies OutputType));
  } catch (error) {
    return new Response(
      superjson.stringify({ error: error instanceof Error ? error.message : "Unknown error" }),
      { status: 400 },
    );
  }
}