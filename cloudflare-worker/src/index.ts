export interface Env {
  DB: D1Database;
  MEDIA_BUCKET: R2Bucket;
  ADMIN_API_SECRET: string;
  WORKER_AUTH_SECRET: string;
  GEMINI_API_KEY?: string;
  MEDIA_TTL_MS?: string;
}

const VALID_REPORT_REASONS = new Set([
  "Wrong Answer",
  "Typo / Formula / LaTeX Error",
  "Out of NCERT / Deleted Syllabus",
  "Out of NCERT / Out of Syllabus",
  "Unclear / Missing Diagram",
  "Ambiguous / Multiple Correct Options",
  "Wrong NCERT Page / Line Reference",
  "Better Shortcut / Bounty Tip",
]);

const MAX_PHOTO_BYTES = 1024 * 1024; // < 1 MB
const MAX_VIDEO_BYTES = 5 * 1024 * 1024; // < 5 MB
const MAX_PHOTOS_PER_USER_ROOM = 10;
const MAX_VOICE_SECONDS = 15;
const MAX_VIDEO_SECONDS = 5;
const DEFAULT_MEDIA_TTL_MS = 90_000;

function corsHeaders(origin = "*"): HeadersInit {
  return {
    "Access-Control-Allow-Origin": origin,
    "Access-Control-Allow-Methods": "GET, POST, DELETE, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type, Authorization, X-User-Id, X-Username",
  };
}

function jsonResponse(data: unknown, status = 200): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      ...corsHeaders(),
    },
  });
}

function getUserContext(request: Request): { uid: string; username: string } | null {
  const uid = request.headers.get("X-User-Id")?.trim() ?? "";
  if (!uid || !/^[a-zA-Z0-9_-]{3,128}$/.test(uid)) return null;
  const username = (request.headers.get("X-Username")?.trim() || "aspirant").slice(0, 40);
  return { uid, username };
}

function isAuthorizedAdmin(request: Request, env: Env): boolean {
  const auth = request.headers.get("Authorization") ?? "";
  const token = auth.startsWith("Bearer ") ? auth.slice(7).trim() : "";
  return Boolean(env.ADMIN_API_SECRET && token.length > 0 && token === env.ADMIN_API_SECRET);
}

/**
 * Purges expired Secret Chat shared media (> 90s) from both R2 object storage and D1 registry.
 */
async function purgeExpiredMedia(env: Env, nowMs: number): Promise<number> {
  const expired = await env.DB.prepare(
    `SELECT id, r2_key FROM shared_media WHERE expires_at <= ?1 LIMIT 100`
  )
    .bind(nowMs)
    .all<{ id: string; r2_key: string }>();

  const rows = expired.results ?? [];
  if (rows.length === 0) return 0;

  const r2Keys = rows.map((r) => r.r2_key);
  await env.MEDIA_BUCKET.delete(r2Keys);

  const deleteStmts = rows.map((r) =>
    env.DB.prepare(`DELETE FROM shared_media WHERE id = ?1`).bind(r.id)
  );
  await env.DB.batch(deleteStmts);
  return rows.length;
}

export default {
  async fetch(request: Request, env: Env, ctx: ExecutionContext): Promise<Response> {
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders() });
    }

    const url = new URL(request.url);
    const path = url.pathname;
    const nowMs = Date.now();

    try {
      // =========================================================================
      // 0. HEALTH CHECK & UNIFIED GEMINI AI RELAY + LIVE CONFIG / KEYS / CRM
      // =========================================================================
      if (request.method === "GET" && (path === "/health" || path === "/")) {
        let d1Ok = false;
        try {
          await env.DB.prepare("SELECT 1 AS ok").first();
          d1Ok = true;
        } catch {
          d1Ok = false;
        }
        return jsonResponse({
          ok: true,
          worker: "dinuv2",
          d1Ok,
          r2Ok: Boolean(env.MEDIA_BUCKET),
          aiRelayConfigured: Boolean(env.GEMINI_API_KEY && env.GEMINI_API_KEY.length > 10),
          timestamp: nowMs,
        });
      }

      if (request.method === "POST" && path === "/api/ai/generate") {
        const body = (await request.json()) as {
          parts?: Array<{ text?: string; inlineData?: { mimeType: string; data: string } }>;
          primaryModel?: string;
          fallbackModel?: string;
          temperature?: number;
          adminKeyOverride?: string;
        };
        const headerKey = request.headers.get("X-Admin-Gemini-Key")?.trim() ?? "";
        const apiKey = (env.GEMINI_API_KEY?.trim() || body.adminKeyOverride?.trim() || headerKey);
        if (!apiKey || apiKey.startsWith("your_")) {
          return jsonResponse(
            {
              ok: false,
              error: "Admin Gemini API key is not configured on Worker or Admin Command Hub.",
            },
            503
          );
        }
        const parts = Array.isArray(body.parts) ? body.parts : [];
        if (parts.length === 0) {
          return jsonResponse({ ok: false, error: "Empty prompt parts" }, 400);
        }

        const models = Array.from(
          new Set([
            body.primaryModel?.trim() || "gemini-2.5-flash",
            body.fallbackModel?.trim() || "gemini-2.5-flash-lite",
            "gemini-2.0-flash",
          ])
        );

        let lastError = "AI generation failed";
        for (const model of models) {
          try {
            const geminiUrl = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(
              model
            )}:generateContent?key=${encodeURIComponent(apiKey)}`;
            const geminiResp = await fetch(geminiUrl, {
              method: "POST",
              headers: { "Content-Type": "application/json" },
              body: JSON.stringify({
                contents: [{ parts }],
                generationConfig: {
                  temperature: typeof body.temperature === "number" ? body.temperature : 0.35,
                },
              }),
            });
            const rawText = await geminiResp.text();
            if (!geminiResp.ok) {
              lastError = `HTTP ${geminiResp.status} (${model}): ${rawText.slice(0, 260)}`;
              continue;
            }
            const parsed = JSON.parse(rawText) as {
              candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
            };
            const outText =
              parsed.candidates?.[0]?.content?.parts
                ?.map((p) => p.text ?? "")
                .join("\n")
                .trim() ?? "";
            if (outText) {
              return jsonResponse({ ok: true, modelUsed: model, text: outText });
            }
            lastError = `Empty response from ${model}`;
          } catch (e) {
            lastError = e instanceof Error ? e.message : String(e);
          }
        }
        return jsonResponse({ ok: false, error: lastError }, 502);
      }

      if (request.method === "GET" && path === "/api/config/live") {
        const row = await env.DB.prepare(
          `SELECT config_json, version, updated_at FROM live_config WHERE id = 'global'`
        ).first<{ config_json: string; version: number; updated_at: number }>();
        if (!row) {
          return jsonResponse({ ok: true, version: 1, config: {} });
        }
        return jsonResponse({
          ok: true,
          version: row.version,
          updatedAt: row.updated_at,
          config: JSON.parse(row.config_json || "{}"),
        });
      }

      if (request.method === "POST" && path === "/api/config/live") {
        const body = (await request.json()) as { config?: Record<string, unknown>; version?: number };
        const serialized = JSON.stringify(body.config ?? body ?? {});
        const existing = await env.DB.prepare(
          `SELECT version FROM live_config WHERE id = 'global'`
        ).first<{ version: number }>();
        const nextVer = Math.max(body.version ?? 1, (existing?.version ?? 0) + 1);
        await env.DB.prepare(
          `INSERT INTO live_config (id, config_json, version, updated_at)
           VALUES ('global', ?1, ?2, ?3)
           ON CONFLICT(id) DO UPDATE SET
             config_json = excluded.config_json,
             version = excluded.version,
             updated_at = excluded.updated_at`
        )
          .bind(serialized, nextVer, nowMs)
          .run();
        return jsonResponse({ ok: true, version: nextVer, updatedAt: nowMs });
      }

      if (request.method === "GET" && path === "/api/keys") {
        await env.DB.prepare(`DELETE FROM access_keys WHERE expires_at > 0 AND expires_at <= ?1`)
          .bind(nowMs)
          .run();
        const res = await env.DB.prepare(
          `SELECT id, access_key, key_type, uses_remaining, max_uses, expires_at, created_by, is_revoked, created_at
           FROM access_keys WHERE is_revoked = 0 ORDER BY created_at DESC LIMIT 100`
        ).all();
        return jsonResponse({ ok: true, keys: res.results ?? [] });
      }

      if (request.method === "POST" && path === "/api/keys") {
        const body = (await request.json()) as {
          id?: string;
          accessKey?: string;
          keyType?: string;
          usesRemaining?: number;
          maxUses?: number;
          expiresAtMillis?: number;
          createdBy?: string;
          revoke?: boolean;
        };
        if (body.revoke && body.id) {
          await env.DB.prepare(`DELETE FROM access_keys WHERE id = ?1`).bind(body.id).run();
          return jsonResponse({ ok: true, revoked: true });
        }
        const key = (body.accessKey ?? "").trim().toUpperCase();
        if (key.length < 5 || key.length > 11) {
          return jsonResponse({ ok: false, error: "Access key must be 5 to 11 chars" }, 400);
        }
        const id = body.id || `key_${crypto.randomUUID().replace(/-/g, "").slice(0, 12)}`;
        const keyType = body.keyType === "LIMITED_USE" ? "LIMITED_USE" : "UNLIMITED";
        const uses = Math.max(1, body.usesRemaining ?? 1);
        await env.DB.prepare(
          `INSERT INTO access_keys (id, access_key, key_type, uses_remaining, max_uses, expires_at, created_by, is_revoked, created_at)
           VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, 0, ?8)
           ON CONFLICT(access_key) DO UPDATE SET
             key_type = excluded.key_type,
             uses_remaining = excluded.uses_remaining,
             max_uses = excluded.max_uses,
             expires_at = excluded.expires_at,
             is_revoked = 0`
        )
          .bind(id, key, keyType, uses, body.maxUses ?? uses, body.expiresAtMillis ?? 0, body.createdBy ?? "Admin", nowMs)
          .run();
        return jsonResponse({ ok: true, id, accessKey: key });
      }

      if (request.method === "POST" && path === "/api/keys/redeem") {
        const body = (await request.json()) as { accessKey?: string };
        const cleanKey = (body.accessKey ?? "").trim().toUpperCase();
        if (!cleanKey) return jsonResponse({ ok: false, valid: false }, 400);
        const row = await env.DB.prepare(
          `SELECT id, key_type, uses_remaining, expires_at FROM access_keys
           WHERE UPPER(access_key) = ?1 AND is_revoked = 0`
        )
          .bind(cleanKey)
          .first<{ id: string; key_type: string; uses_remaining: number; expires_at: number }>();
        if (!row) return jsonResponse({ ok: false, valid: false, error: "Invalid key" }, 404);
        if (row.expires_at > 0 && row.expires_at <= nowMs) {
          await env.DB.prepare(`DELETE FROM access_keys WHERE id = ?1`).bind(row.id).run();
          return jsonResponse({ ok: false, valid: false, error: "Key expired" }, 410);
        }
        let remaining = row.uses_remaining;
        if (row.key_type === "LIMITED_USE") {
          remaining = row.uses_remaining - 1;
          if (remaining <= 0) {
            await env.DB.prepare(`DELETE FROM access_keys WHERE id = ?1`).bind(row.id).run();
          } else {
            await env.DB.prepare(`UPDATE access_keys SET uses_remaining = ?1 WHERE id = ?2`)
              .bind(remaining, row.id)
              .run();
          }
        }
        return jsonResponse({ ok: true, valid: true, usesRemaining: Math.max(0, remaining) });
      }

      if (request.method === "GET" && path === "/api/crm/students") {
        const res = await env.DB.prepare(
          `SELECT user_id, payload_json, updated_at FROM crm_students ORDER BY updated_at DESC LIMIT 500`
        ).all();
        return jsonResponse({ ok: true, students: res.results ?? [] });
      }

      if (request.method === "POST" && path === "/api/crm/students/action") {
        const body = (await request.json()) as {
          userId?: string;
          payloadJson?: string;
          audit?: {
            id?: string;
            adminLabel?: string;
            action?: string;
            targetUserId?: string;
            targetLabel?: string;
            details?: string;
          };
        };
        const stmts: D1PreparedStatement[] = [];
        if (body.userId && body.payloadJson) {
          stmts.push(
            env.DB.prepare(
              `INSERT INTO crm_students (user_id, payload_json, updated_at)
               VALUES (?1, ?2, ?3)
               ON CONFLICT(user_id) DO UPDATE SET payload_json = excluded.payload_json, updated_at = excluded.updated_at`
            ).bind(body.userId, body.payloadJson, nowMs)
          );
        }
        if (body.audit?.action) {
          const aid = body.audit.id || `aud_${crypto.randomUUID().replace(/-/g, "").slice(0, 12)}`;
          stmts.push(
            env.DB.prepare(
              `INSERT INTO admin_audit_logs (id, admin_label, action, target_user_id, target_label, details, created_at)
               VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7)`
            ).bind(
              aid,
              body.audit.adminLabel ?? "Admin",
              body.audit.action,
              body.audit.targetUserId ?? "",
              body.audit.targetLabel ?? "",
              body.audit.details ?? "",
              nowMs
            )
          );
        }
        if (stmts.length > 0) await env.DB.batch(stmts);
        return jsonResponse({ ok: true, updatedAt: nowMs });
      }

      if (request.method === "GET" && path === "/api/crm/audit") {
        const res = await env.DB.prepare(
          `SELECT id, admin_label, action, target_user_id, target_label, details, created_at
           FROM admin_audit_logs ORDER BY created_at DESC LIMIT 120`
        ).all();
        return jsonResponse({ ok: true, logs: res.results ?? [] });
      }

      // =========================================================================
      // 1. DELTA VERSION SYNC & MCQ VAULT ENDPOINTS
      // =========================================================================
      if (request.method === "GET" && path === "/api/sync/versions") {
        const subject = url.searchParams.get("subject")?.toUpperCase();
        const stmt = subject
          ? env.DB.prepare(
              `SELECT module_id, subject, chapter, version_number, question_count, updated_at
               FROM module_versions WHERE subject = ?1 ORDER BY chapter ASC`
            ).bind(subject)
          : env.DB.prepare(
              `SELECT module_id, subject, chapter, version_number, question_count, updated_at
               FROM module_versions ORDER BY subject ASC, chapter ASC`
            );

        const res = await stmt.all();
        return jsonResponse({
          syncedAt: nowMs,
          modules: res.results ?? [],
        });
      }

      if (request.method === "GET" && path === "/api/mcqs") {
        const subject = url.searchParams.get("subject")?.toUpperCase() || null;
        const moduleId = url.searchParams.get("moduleId") || null;
        const levelParam = url.searchParams.get("level");
        const sinceVersion = Math.max(0, Number(url.searchParams.get("sinceVersion") ?? "0") || 0);
        const limit = Math.min(180, Math.max(1, Number(url.searchParams.get("limit") ?? "45") || 45));
        const offset = Math.max(0, Number(url.searchParams.get("offset") ?? "0") || 0);

        const clauses: string[] = ["version_number > ?1"];
        const bindings: unknown[] = [sinceVersion];

        if (subject) {
          bindings.push(subject);
          clauses.push(`subject = ?${bindings.length}`);
        }
        if (moduleId) {
          bindings.push(moduleId);
          clauses.push(`module_id = ?${bindings.length}`);
        }
        if (levelParam) {
          const lvl = Number(levelParam);
          if (lvl >= 1 && lvl <= 4) {
            bindings.push(lvl);
            clauses.push(`level = ?${bindings.length}`);
          }
        }

        bindings.push(limit, offset);
        const sql = `
          SELECT id, module_id, subject, chapter, level, stem, options_json,
                 correct_index, ncert_ref, explanation, shortcut_trick,
                 topper_attribution, diagram_r2_key, is_trap, version_number, updated_at
          FROM questions
          WHERE ${clauses.join(" AND ")}
          ORDER BY level ASC, updated_at DESC
          LIMIT ?${bindings.length - 1} OFFSET ?${bindings.length}
        `;

        const res = await env.DB.prepare(sql).bind(...bindings).all();
        return jsonResponse({
          count: (res.results ?? []).length,
          questions: res.results ?? [],
        });
      }

      // Serve static compressed WebP diagram / PDF module asset from R2
      if (request.method === "GET" && path.startsWith("/api/assets/")) {
        const key = decodeURIComponent(path.replace("/api/assets/", ""));
        if (!key || key.includes("..")) return jsonResponse({ error: "Invalid asset key" }, 400);
        const obj = await env.MEDIA_BUCKET.get(key);
        if (!obj) return jsonResponse({ error: "Asset not found" }, 404);
        const headers = new Headers(corsHeaders());
        obj.writeHttpMetadata(headers);
        headers.set("Cache-Control", "public, max-age=86400");
        return new Response(obj.body, { headers });
      }

      // Admin bulk MCQ upsert + bump module version for delta sync
      if (request.method === "POST" && path === "/api/mcqs/bulk") {
        if (!isAuthorizedAdmin(request, env)) {
          return jsonResponse({ error: "Admin authorization required" }, 403);
        }
        const body = (await request.json()) as {
          moduleId: string;
          subject: string;
          chapter: string;
          questions: Array<{
            id: string;
            level: number;
            stem: string;
            options: string[];
            correctIndex: number;
            ncertRef: string;
            explanation: string;
            shortcutTrick?: string;
            diagramR2Key?: string | null;
            isTrap?: boolean;
          }>;
        };

        if (!body?.moduleId || !Array.isArray(body.questions) || body.questions.length === 0) {
          return jsonResponse({ error: "moduleId and non-empty questions array required" }, 400);
        }

        const existingMod = await env.DB.prepare(
          `SELECT version_number FROM module_versions WHERE module_id = ?1`
        )
          .bind(body.moduleId)
          .first<{ version_number: number }>();

        const nextVersion = (existingMod?.version_number ?? 0) + 1;

        const stmts: D1PreparedStatement[] = body.questions.slice(0, 200).map((q) =>
          env.DB.prepare(
            `INSERT INTO questions
             (id, module_id, subject, chapter, level, stem, options_json, correct_index,
              ncert_ref, explanation, shortcut_trick, diagram_r2_key, is_trap, version_number, updated_at)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13, ?14, ?15)
             ON CONFLICT(id) DO UPDATE SET
               level = excluded.level,
               stem = excluded.stem,
               options_json = excluded.options_json,
               correct_index = excluded.correct_index,
               ncert_ref = excluded.ncert_ref,
               explanation = excluded.explanation,
               shortcut_trick = excluded.shortcut_trick,
               diagram_r2_key = excluded.diagram_r2_key,
               is_trap = excluded.is_trap,
               version_number = excluded.version_number,
               updated_at = excluded.updated_at`
          ).bind(
            q.id,
            body.moduleId,
            body.subject.toUpperCase(),
            body.chapter,
            Math.min(4, Math.max(1, q.level || 1)),
            q.stem,
            JSON.stringify(q.options.slice(0, 4)),
            Math.min(3, Math.max(0, q.correctIndex || 0)),
            q.ncertRef,
            q.explanation,
            q.shortcutTrick ?? "",
            q.diagramR2Key ?? null,
            q.isTrap ? 1 : 0,
            nextVersion,
            nowMs
          )
        );

        stmts.push(
          env.DB.prepare(
            `INSERT INTO module_versions (module_id, subject, chapter, version_number, question_count, updated_at)
             VALUES (?1, ?2, ?3, ?4, (SELECT COUNT(*) FROM questions WHERE module_id = ?1), ?5)
             ON CONFLICT(module_id) DO UPDATE SET
               version_number = excluded.version_number,
               question_count = (SELECT COUNT(*) FROM questions WHERE module_id = ?1),
               updated_at = excluded.updated_at`
          ).bind(body.moduleId, body.subject.toUpperCase(), body.chapter, nextVersion, nowMs)
        );

        await env.DB.batch(stmts);
        return jsonResponse({ ok: true, moduleId: body.moduleId, versionNumber: nextVersion });
      }

      // =========================================================================
      // 2. 90-SECOND AUTOMATIC SERVER DELETION FOR SHARED SECRET CHAT MEDIA
      // =========================================================================
      if (request.method === "POST" && path === "/api/media/upload") {
        const user = getUserContext(request);
        if (!user) return jsonResponse({ error: "Valid X-User-Id header required" }, 401);

        // opportunistically purge expired items in background
        ctx.waitUntil(purgeExpiredMedia(env, nowMs));

        const form = await request.formData();
        const file = form.get("file");
        const roomId = String(form.get("roomId") ?? "").trim();
        const mediaType = String(form.get("mediaType") ?? "").trim().toUpperCase();
        const durationSeconds = Math.max(0, Number(form.get("durationSeconds") ?? "0") || 0);

        if (!(file instanceof File)) {
          return jsonResponse({ error: "Missing binary 'file' field" }, 400);
        }
        if (!/^[a-zA-Z0-9_-]{3,128}$/.test(roomId)) {
          return jsonResponse({ error: "Invalid roomId" }, 400);
        }
        if (!["PHOTO", "VOICE", "VIDEO"].includes(mediaType)) {
          return jsonResponse({ error: "mediaType must be PHOTO, VOICE, or VIDEO" }, 400);
        }

        // Strict size, count & duration guardrails
        if (mediaType === "PHOTO") {
          if (file.size > MAX_PHOTO_BYTES) {
            return jsonResponse({ error: "Photo exceeds strict 1 MB limit" }, 413);
          }
          const activeCount = await env.DB.prepare(
            `SELECT COUNT(*) AS cnt FROM shared_media
             WHERE room_id = ?1 AND uploader_uid = ?2 AND media_type = 'PHOTO' AND expires_at > ?3`
          )
            .bind(roomId, user.uid, nowMs)
            .first<{ cnt: number }>();
          if ((activeCount?.cnt ?? 0) >= MAX_PHOTOS_PER_USER_ROOM) {
            return jsonResponse({ error: "Max 10 active photos per user in this chat" }, 429);
          }
        } else if (mediaType === "VOICE") {
          if (durationSeconds > MAX_VOICE_SECONDS || file.size > MAX_PHOTO_BYTES) {
            return jsonResponse({ error: "Voice notes are capped at 15 seconds" }, 413);
          }
        } else if (mediaType === "VIDEO") {
          if (durationSeconds > MAX_VIDEO_SECONDS || file.size > MAX_VIDEO_BYTES) {
            return jsonResponse({ error: "Videos are capped at 5 seconds and 5 MB" }, 413);
          }
        }

        const ttlMs = Math.min(DEFAULT_MEDIA_TTL_MS, Number(env.MEDIA_TTL_MS ?? DEFAULT_MEDIA_TTL_MS) || DEFAULT_MEDIA_TTL_MS);
        const mediaId = `med_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
        const r2Key = `ephemeral/${roomId}/${mediaId}`;
        const expiresAt = nowMs + ttlMs;

        await env.MEDIA_BUCKET.put(r2Key, await file.arrayBuffer(), {
          httpMetadata: {
            contentType: file.type || "application/octet-stream",
            cacheControl: "no-store",
          },
          customMetadata: {
            roomId,
            uploaderUid: user.uid,
            expiresAt: String(expiresAt),
          },
        });

        await env.DB.prepare(
          `INSERT INTO shared_media
           (id, room_id, uploader_uid, media_type, mime_type, size_bytes, duration_seconds, r2_key, created_at, expires_at)
           VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10)`
        )
          .bind(
            mediaId,
            roomId,
            user.uid,
            mediaType,
            file.type || "application/octet-stream",
            file.size,
            durationSeconds,
            r2Key,
            nowMs,
            expiresAt
          )
          .run();

        return jsonResponse(
          {
            mediaId,
            roomId,
            mediaType,
            expiresAt,
            ttlSeconds: Math.round(ttlMs / 1000),
            url: `/api/media/${mediaId}`,
          },
          201
        );
      }

      if (request.method === "GET" && path.startsWith("/api/media/")) {
        const mediaId = path.replace("/api/media/", "").trim();
        if (!/^[a-zA-Z0-9_-]{4,64}$/.test(mediaId)) {
          return jsonResponse({ error: "Invalid mediaId" }, 400);
        }

        const record = await env.DB.prepare(
          `SELECT id, r2_key, mime_type, expires_at FROM shared_media WHERE id = ?1`
        )
          .bind(mediaId)
          .first<{ id: string; r2_key: string; mime_type: string; expires_at: number }>();

        if (!record) return jsonResponse({ error: "Media deleted or not found" }, 404);

        // Enforce strict 90-second expiry even before next Cron tick
        if (record.expires_at <= nowMs) {
          ctx.waitUntil(
            Promise.all([
              env.MEDIA_BUCKET.delete(record.r2_key),
              env.DB.prepare(`DELETE FROM shared_media WHERE id = ?1`).bind(record.id).run(),
            ])
          );
          return jsonResponse({ error: "Media expired after 90 seconds and purged from server" }, 410);
        }

        const obj = await env.MEDIA_BUCKET.get(record.r2_key);
        if (!obj) {
          ctx.waitUntil(env.DB.prepare(`DELETE FROM shared_media WHERE id = ?1`).bind(record.id).run());
          return jsonResponse({ error: "Media unavailable" }, 404);
        }

        const headers = new Headers(corsHeaders());
        headers.set("Content-Type", record.mime_type);
        headers.set("Cache-Control", "no-store, max-age=0");
        headers.set("X-Media-Expires-At", String(record.expires_at));
        return new Response(obj.body, { headers });
      }

      if (request.method === "DELETE" && path.startsWith("/api/media/")) {
        const user = getUserContext(request);
        if (!user) return jsonResponse({ error: "Authentication required" }, 401);

        const mediaId = path.replace("/api/media/", "").trim();
        const record = await env.DB.prepare(
          `SELECT id, r2_key, uploader_uid FROM shared_media WHERE id = ?1`
        )
          .bind(mediaId)
          .first<{ id: string; r2_key: string; uploader_uid: string }>();

        if (!record) return jsonResponse({ ok: true, alreadyDeleted: true });
        if (record.uploader_uid !== user.uid && !isAuthorizedAdmin(request, env)) {
          return jsonResponse({ error: "Forbidden" }, 403);
        }

        await env.MEDIA_BUCKET.delete(record.r2_key);
        await env.DB.prepare(`DELETE FROM shared_media WHERE id = ?1`).bind(record.id).run();
        return jsonResponse({ ok: true, deletedId: mediaId });
      }

      // =========================================================================
      // 3. REPORTING BOUNTIES ACROSS QUESTION MODULES
      // =========================================================================
      if (request.method === "POST" && path === "/api/reports") {
        const user = getUserContext(request);
        if (!user) return jsonResponse({ error: "Valid X-User-Id header required" }, 401);

        const body = (await request.json()) as {
          questionId: string;
          moduleId: string;
          reason: string;
          note?: string;
        };

        if (!body?.questionId || !body?.moduleId || !VALID_REPORT_REASONS.has(body.reason)) {
          return jsonResponse({ error: "Valid questionId, moduleId, and one of the 7 reasons required" }, 400);
        }

        // Prevent duplicate open reports from the exact same user on the same question
        const dup = await env.DB.prepare(
          `SELECT id FROM question_reports
           WHERE question_id = ?1 AND reporter_uid = ?2 AND status = 'OPEN'`
        )
          .bind(body.questionId, user.uid)
          .first<{ id: string }>();

        if (dup) {
          return jsonResponse({ ok: true, deduplicated: true, reportId: dup.id });
        }

        const reportId = `rep_${crypto.randomUUID().replace(/-/g, "").slice(0, 14)}`;
        await env.DB.prepare(
          `INSERT INTO question_reports
           (id, question_id, module_id, reporter_uid, reporter_username, reason, note, status, bounty_awarded, created_at)
           VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, 'OPEN', 0, ?8)`
        )
          .bind(
            reportId,
            body.questionId.slice(0, 128),
            body.moduleId.slice(0, 128),
            user.uid,
            user.username,
            body.reason,
            (body.note ?? "").trim().slice(0, 500),
            nowMs
          )
          .run();

        const agg = await env.DB.prepare(
          `SELECT COUNT(*) AS report_count FROM question_reports
           WHERE question_id = ?1 AND status = 'OPEN'`
        )
          .bind(body.questionId)
          .first<{ report_count: number }>();

        return jsonResponse(
          {
            ok: true,
            reportId,
            openReportsOnQuestion: agg?.report_count ?? 1,
          },
          201
        );
      }

      // Admin aggregated view across all question modules (deduplicated per questionId)
      if (request.method === "GET" && path === "/api/admin/reports") {
        if (!isAuthorizedAdmin(request, env)) {
          return jsonResponse({ error: "Admin authorization required" }, 403);
        }
        const moduleId = url.searchParams.get("moduleId");
        const sql = moduleId
          ? `SELECT r.question_id, r.module_id, q.subject, q.chapter, q.stem,
                    COUNT(*) AS report_count,
                    GROUP_CONCAT(DISTINCT r.reason) AS reasons,
                    MAX(r.created_at) AS latest_reported_at
             FROM question_reports r
             LEFT JOIN questions q ON q.id = r.question_id
             WHERE r.status = 'OPEN' AND r.module_id = ?1
             GROUP BY r.question_id, r.module_id
             ORDER BY report_count DESC, latest_reported_at DESC`
          : `SELECT r.question_id, r.module_id, q.subject, q.chapter, q.stem,
                    COUNT(*) AS report_count,
                    GROUP_CONCAT(DISTINCT r.reason) AS reasons,
                    MAX(r.created_at) AS latest_reported_at
             FROM question_reports r
             LEFT JOIN questions q ON q.id = r.question_id
             WHERE r.status = 'OPEN'
             GROUP BY r.question_id, r.module_id
             ORDER BY report_count DESC, latest_reported_at DESC
             LIMIT 100`;

        const res = moduleId
          ? await env.DB.prepare(sql).bind(moduleId).all()
          : await env.DB.prepare(sql).all();

        return jsonResponse({
          openClusters: res.results ?? [],
        });
      }

      // Admin resolve question report cluster across module + award bounties + bump module version
      if (request.method === "POST" && path === "/api/admin/reports/resolve") {
        if (!isAuthorizedAdmin(request, env)) {
          return jsonResponse({ error: "Admin authorization required" }, 403);
        }

        const body = (await request.json()) as {
          questionId: string;
          moduleId: string;
          resolution: "APPROVE_BOUNTY" | "REJECT";
          updatedCorrectIndex?: number;
          updatedExplanation?: string;
          approvedTopperShortcut?: string;
          topperUsername?: string;
        };

        if (!body?.questionId || !body?.moduleId) {
          return jsonResponse({ error: "questionId and moduleId required" }, 400);
        }

        const openReports = await env.DB.prepare(
          `SELECT id, reporter_uid, reporter_username, reason, note
           FROM question_reports
           WHERE question_id = ?1 AND module_id = ?2 AND status = 'OPEN'`
        )
          .bind(body.questionId, body.moduleId)
          .all<{ id: string; reporter_uid: string; reporter_username: string; reason: string; note: string }>();

        const rows = openReports.results ?? [];
        if (rows.length === 0) {
          return jsonResponse({ ok: true, resolvedCount: 0, bountiesAwarded: 0 });
        }

        const targetStatus = body.resolution === "REJECT" ? "REJECTED" : "RESOLVED";
        const stmts: D1PreparedStatement[] = [
          env.DB.prepare(
            `UPDATE question_reports
             SET status = ?1, bounty_awarded = ?2, resolved_at = ?3
             WHERE question_id = ?4 AND module_id = ?5 AND status = 'OPEN'`
          ).bind(targetStatus, body.resolution === "APPROVE_BOUNTY" ? 1 : 0, nowMs, body.questionId, body.moduleId),
        ];

        let bountiesAwarded = 0;
        if (body.resolution === "APPROVE_BOUNTY") {
          const seenReporters = new Set<string>();
          for (const r of rows) {
            if (seenReporters.has(r.reporter_uid)) continue;
            seenReporters.add(r.reporter_uid);
            const isShortcut = r.reason === "Better Shortcut / Bounty Tip";
            const bountyId = `bty_${crypto.randomUUID().replace(/-/g, "").slice(0, 14)}`;
            stmts.push(
              env.DB.prepare(
                `INSERT INTO user_bounties
                 (id, user_id, username, question_id, module_id, badge_type, xp_awarded, shortcut_text, awarded_at)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9)`
              ).bind(
                bountyId,
                r.reporter_uid,
                r.reporter_username,
                body.questionId,
                body.moduleId,
                isShortcut ? "TOPPER_SHORTCUT" : "ERROR_HUNTER",
                isShortcut ? 50 : 25,
                isShortcut ? (body.approvedTopperShortcut || r.note).slice(0, 300) : "",
                nowMs
              )
            );
            bountiesAwarded++;
          }

          // Patch question in D1 & bump module version so all offline clients pull the fix cleanly
          const nextMod = await env.DB.prepare(
            `SELECT version_number FROM module_versions WHERE module_id = ?1`
          )
            .bind(body.moduleId)
            .first<{ version_number: number }>();
          const bumpedVer = (nextMod?.version_number ?? 1) + 1;

          const attribution = body.approvedTopperShortcut
            ? `Topper Shortcut by @${(body.topperUsername || rows[0].reporter_username).slice(0, 32)}`
            : "";

          stmts.push(
            env.DB.prepare(
              `UPDATE questions
               SET correct_index = COALESCE(?1, correct_index),
                   explanation = COALESCE(?2, explanation),
                   shortcut_trick = CASE WHEN ?3 != '' THEN ?3 ELSE shortcut_trick END,
                   topper_attribution = CASE WHEN ?4 != '' THEN ?4 ELSE topper_attribution END,
                   version_number = ?5,
                   updated_at = ?6
               WHERE id = ?7`
            ).bind(
              body.updatedCorrectIndex ?? null,
              body.updatedExplanation ?? null,
              body.approvedTopperShortcut ?? "",
              attribution,
              bumpedVer,
              nowMs,
              body.questionId
            ),
            env.DB.prepare(
              `UPDATE module_versions SET version_number = ?1, updated_at = ?2 WHERE module_id = ?3`
            ).bind(bumpedVer, nowMs, body.moduleId)
          );
        }

        await env.DB.batch(stmts);
        return jsonResponse({
          ok: true,
          resolvedCount: rows.length,
          bountiesAwarded,
          status: targetStatus,
        });
      }

      if (request.method === "GET" && path === "/api/bounties/me") {
        const user = getUserContext(request);
        if (!user) return jsonResponse({ error: "Valid X-User-Id header required" }, 401);
        const res = await env.DB.prepare(
          `SELECT id, question_id, module_id, badge_type, xp_awarded, shortcut_text, awarded_at
           FROM user_bounties WHERE user_id = ?1 ORDER BY awarded_at DESC LIMIT 50`
        )
          .bind(user.uid)
          .all();
        return jsonResponse({ bounties: res.results ?? [] });
      }

      if (request.method === "GET" && path === "/api/app/version") {
        const row = await env.DB.prepare(
          `SELECT payload_json, version_number FROM live_config WHERE id = 'app_version'`
        ).first<{ payload_json: string; version_number: number }>();
        if (row?.payload_json) {
          const parsed = JSON.parse(row.payload_json) as Record<string, unknown>;
          return jsonResponse({
            versionCode: parsed.versionCode ?? row.version_number ?? 1,
            versionName: parsed.versionName ?? "1.0",
            mandatory: Boolean(parsed.mandatory ?? false),
            downloadUrl: parsed.downloadUrl ?? "",
            releaseNotes:
              parsed.releaseNotes ??
              "नए अल्ट्रा-एडवांस्ड हिंदी प्रश्न, 3D मॉडल्स और परफॉर्मेंस सुधार उपलब्ध हैं।",
            contentManifestVersion: parsed.contentManifestVersion ?? 1,
          });
        }
        return jsonResponse({
          versionCode: 1,
          versionName: "1.0",
          mandatory: false,
          downloadUrl: "",
          releaseNotes: "DINU NEET 2027 V2 Live & Up-to-date",
          contentManifestVersion: 1,
        });
      }

      if (request.method === "POST" && path === "/api/app/version") {
        const body = await request.json<{
          versionCode?: number;
          versionName?: string;
          mandatory?: boolean;
          downloadUrl?: string;
          releaseNotes?: string;
          contentManifestVersion?: number;
        }>();
        const verCode = Math.max(1, Number(body.versionCode ?? 1));
        const nowMs = Date.now();
        const payload = {
          versionCode: verCode,
          versionName: body.versionName || "1.0",
          mandatory: Boolean(body.mandatory),
          downloadUrl: body.downloadUrl || "",
          releaseNotes: body.releaseNotes || "",
          contentManifestVersion: Math.max(1, Number(body.contentManifestVersion ?? 1)),
        };
        await env.DB.prepare(
          `INSERT OR REPLACE INTO live_config (id, payload_json, version_number, updated_at)
           VALUES ('app_version', ?1, ?2, ?3)`
        )
          .bind(JSON.stringify(payload), verCode, nowMs)
          .run();
        return jsonResponse({ ok: true, ...payload });
      }

      return jsonResponse({ error: "Route not found" }, 404);
    } catch (err) {
      return jsonResponse(
        { error: err instanceof Error ? err.message : "Internal Worker Error" },
        500
      );
    }
  },

  // Scheduled Cron Handler: Automatic 90-second media sweep across R2 + D1
  async scheduled(_event: ScheduledEvent, env: Env, ctx: ExecutionContext): Promise<void> {
    ctx.waitUntil(purgeExpiredMedia(env, Date.now()));
  },
};
