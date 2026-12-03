const ALLOWED_MODELS = new Set([
  "gemini-3.8-flash",
  "gemini-flash-latest",
  "gemini-flash-lite-latest",
  "gemini-2.5-pro",
  "gemini-pro-latest",
]);

const MAX_BODY_BYTES = 8 * 1024 * 1024; // 8 MB

function jsonResponse(status, payload) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8" },
  });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (url.pathname !== "/generate") {
      return jsonResponse(404, { error: "Not found" });
    }

    if (request.method !== "POST") {
      return jsonResponse(405, { error: "Method not allowed" });
    }

    if (env.RATE_LIMITER) {
      const clientIp = request.headers.get("CF-Connecting-IP") || "unknown";
      const { success } = await env.RATE_LIMITER.limit({ key: clientIp });
      if (!success) {
        return jsonResponse(429, { error: "Rate limit exceeded. Try again later." });
      }
    }

    const contentLength = Number(request.headers.get("Content-Length") || "0");
    if (contentLength > MAX_BODY_BYTES) {
      return jsonResponse(413, { error: "Payload too large (max 8 MB)" });
    }

    const rawBody = await request.arrayBuffer();
    if (rawBody.byteLength > MAX_BODY_BYTES) {
      return jsonResponse(413, { error: "Payload too large (max 8 MB)" });
    }

    let body;
    try {
      const decoded = new TextDecoder("utf-8", { fatal: true }).decode(rawBody);
      body = JSON.parse(decoded);
    } catch {
      return jsonResponse(400, { error: "Invalid JSON body" });
    }

    const model = typeof body?.model === "string" ? body.model.trim() : "";
    if (!ALLOWED_MODELS.has(model)) {
      return jsonResponse(400, { error: "Unsupported model" });
    }

    if (!Array.isArray(body?.contents) || body.contents.length === 0) {
      return jsonResponse(400, { error: "Missing contents" });
    }

    if (!env.GEMINI_API_KEY) {
      return jsonResponse(500, { error: "Server API key is not configured" });
    }

    const upstreamUrl = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(
      model
    )}:generateContent`;

    const upstreamResponse = await fetch(upstreamUrl, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-goog-api-key": env.GEMINI_API_KEY,
      },
      body: JSON.stringify({ contents: body.contents }),
    });

    const responseText = await upstreamResponse.text();
    return new Response(responseText, {
      status: upstreamResponse.status,
      headers: {
        "Content-Type":
          upstreamResponse.headers.get("Content-Type") || "application/json; charset=utf-8",
      },
    });
  },
};
