// endpoints/widget/session_POST.ts
//
// PUBLIC endpoint (no internal session). Mints a short-lived widget JWT for an
// external end-user, then the widget sends it as a Bearer token on every
// subsequent call (which verify via getWidgetPrincipal).
//
//   - anonymous: we trust a client-generated random token as a throwaway identity.
//     Every thread/data read for this principal MUST be scoped to its token — that
//     token is the only thing isolating one anonymous visitor from another.
//   - identified: the embedding site signs HMAC-SHA256(externalUserId:issuedAt)
//     with WIDGET_IDENTITY_SECRET (server-to-server, NEVER in the browser). Only a
//     valid signature mints an "identified" session — this is what lets a tool act
//     on that user's real data.
//
// Before this surface reaches the agent, add a per-IP / per-token RATE LIMIT:
// every accepted message triggers an LLM run, so an unthrottled public endpoint is
// a cost-amplification / DoS vector. (Not shipped here — wire your rate limiter.)
import { schema, OutputType } from "./session_POST.schema";
import superjson from "superjson";
import { verifyWidgetIdentity } from "../../helpers/verifyWidgetIdentity";
import { mintWidgetSession } from "../../helpers/widgetSession";
import { handleWidgetCors } from "../../helpers/widgetCors";

// Lets a cross-origin embed's preflight (OPTIONS) reach handleWidgetCors below;
// without it the platform answers every OPTIONS itself, with no CORS headers.
export const flootPreflight = true;

export async function handle(request: Request) {
  // CORS fails closed for cross-origin embeds (ALLOWED_WIDGET_ORIGINS allowlist);
  // same-origin (a support page served by this app itself) is always allowed with
  // no configuration. See helpers/widgetCors.
  const { headers: corsHeaders, early } = handleWidgetCors(request);
  if (early) return early;

  try {
    const input = schema.parse(superjson.parse(await request.text()));

    let sessionToken: string;
    if (input.kind === "anonymous") {
      sessionToken = await mintWidgetSession({
        kind: "anonymous",
        key: input.token,
        // Self-asserted display fields — thread label + supervisor display only,
        // never authorization (see the schema note).
        name: input.name,
        email: input.email,
      });
    } else {
      const secret = (process.env as Record<string, string | undefined>)["WIDGET_IDENTITY_SECRET"];
      if (!secret) {
        throw new Error("WIDGET_IDENTITY_SECRET is not configured on the server.");
      }
      const verification = verifyWidgetIdentity(
        {
          externalUserId: input.externalUserId,
          signature: input.signature,
          issuedAt: input.issuedAt,
        },
        secret,
      );
      if (!verification.valid) {
        return new Response(
          superjson.stringify({ error: verification.error ?? "Unauthorized" }),
          { status: 401, headers: corsHeaders },
        );
      }
      sessionToken = await mintWidgetSession({
        kind: "identified",
        key: input.externalUserId,
        name: input.name,
        email: input.email,
      });
    }

    return new Response(
      superjson.stringify({ sessionToken } satisfies OutputType),
      { status: 200, headers: corsHeaders },
    );
  } catch (error) {
    console.error("Widget session error:", error);
    return new Response(superjson.stringify({ error: "An error occurred" }), {
      status: 400,
      headers: corsHeaders,
    });
  }
}
   87