-- =============================================================================
-- DINU NEET 2027 V2 — SUPABASE MASTER POSTGRESQL SCHEMA (500 MB LEAN CLOUD)
-- Auth, Identity, Realtime, App Locks, Dual-Code Security, Capped Chats & Logs
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- -----------------------------------------------------------------------------
-- 1. HELPER: ADMIN CHECK FUNCTION (JWT Email + Role Verification)
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.is_dinu_admin()
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
  SELECT COALESCE(
    (auth.jwt() ->> 'email') = 'gosaijani950@gmail.com'
    OR EXISTS (
      SELECT 1 FROM public.students s
      WHERE s.id = auth.uid()
        AND s.role IN ('SUPER_ADMIN', 'SUB_ADMIN')
    ),
    false
  );
$$;

-- -----------------------------------------------------------------------------
-- 2. STUDY SQUADS (5-10 Member Groups for Group Leaderboard)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.study_squads (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name TEXT NOT NULL CHECK (char_length(name) BETWEEN 2 AND 60),
  invite_code TEXT NOT NULL UNIQUE CHECK (char_length(invite_code) BETWEEN 4 AND 20),
  leader_id UUID NOT NULL,
  total_score BIGINT NOT NULL DEFAULT 0 CHECK (total_score >= 0),
  total_correct BIGINT NOT NULL DEFAULT 0 CHECK (total_correct >= 0),
  total_attempts BIGINT NOT NULL DEFAULT 0 CHECK (total_attempts >= 0),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- -----------------------------------------------------------------------------
-- 3. STUDENTS (Universal Profile, Dual-Code Security, Shield & Streak Engine)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.students (
  id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
  full_name TEXT NOT NULL CHECK (char_length(full_name) BETWEEN 1 AND 80),
  username TEXT NOT NULL UNIQUE CHECK (char_length(username) BETWEEN 2 AND 40),
  email TEXT NOT NULL DEFAULT '',
  mobile TEXT NOT NULL DEFAULT '' CHECK (char_length(mobile) <= 32),
  security_code TEXT NOT NULL DEFAULT '4829' CHECK (char_length(security_code) BETWEEN 4 AND 32),
  secret_code TEXT NOT NULL DEFAULT 'NEET27' CHECK (char_length(secret_code) BETWEEN 4 AND 32),
  streak_days INTEGER NOT NULL DEFAULT 1 CHECK (streak_days >= 0),
  streak_freezes_left INTEGER NOT NULL DEFAULT 2 CHECK (streak_freezes_left >= 0),
  xp_level INTEGER NOT NULL DEFAULT 1 CHECK (xp_level >= 1),
  total_points BIGINT NOT NULL DEFAULT 0 CHECK (total_points >= 0),
  total_correct BIGINT NOT NULL DEFAULT 0 CHECK (total_correct >= 0),
  total_wrong BIGINT NOT NULL DEFAULT 0 CHECK (total_wrong >= 0),
  shield_tier TEXT NOT NULL DEFAULT 'BRONZE'
    CHECK (shield_tier IN ('BRONZE', 'SILVER', 'GOLD', 'PLATINUM', 'DIAMOND', 'AIIMS_ELITE')),
  shield_protectors_left INTEGER NOT NULL DEFAULT 2 CHECK (shield_protectors_left BETWEEN 0 AND 20),
  group_id UUID REFERENCES public.study_squads(id) ON DELETE SET NULL,
  role TEXT NOT NULL DEFAULT 'STUDENT' CHECK (role IN ('STUDENT', 'SUB_ADMIN', 'SUPER_ADMIN')),
  permissions JSONB NOT NULL DEFAULT '{"resolve_reports": false, "edit_codes": false, "manage_lock": false, "publish_mcqs": false}'::jsonb,
  last_seen_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_students_group ON public.students(group_id);
CREATE INDEX IF NOT EXISTS idx_students_shield_points ON public.students(shield_tier, total_points DESC);

-- Monthly Shield Protector Auto-Refill (run on 1st of month via pg_cron or Edge Function)
CREATE OR REPLACE FUNCTION public.refill_monthly_shield_protectors()
RETURNS void
LANGUAGE sql
SECURITY DEFINER
SET search_path = public
AS $$
  UPDATE public.students
  SET shield_protectors_left = CASE shield_tier
    WHEN 'BRONZE' THEN 2
    WHEN 'SILVER' THEN 3
    WHEN 'GOLD' THEN 4
    WHEN 'PLATINUM' THEN 5
    WHEN 'DIAMOND' THEN 6
    WHEN 'AIIMS_ELITE' THEN 8
    ELSE 2
  END,
  updated_at = NOW();
$$;

-- -----------------------------------------------------------------------------
-- 4. GRANULAR SUB-ADMIN PERMISSIONS
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.admin_permissions (
  student_id UUID PRIMARY KEY REFERENCES public.students(id) ON DELETE CASCADE,
  can_resolve_reports BOOLEAN NOT NULL DEFAULT false,
  can_resolve_suggestions BOOLEAN NOT NULL DEFAULT false,
  can_edit_user_codes BOOLEAN NOT NULL DEFAULT false,
  can_manage_emergency_box BOOLEAN NOT NULL DEFAULT false,
  can_toggle_app_lock BOOLEAN NOT NULL DEFAULT false,
  can_generate_access_keys BOOLEAN NOT NULL DEFAULT false,
  can_upload_mcqs BOOLEAN NOT NULL DEFAULT false,
  granted_by UUID REFERENCES public.students(id) ON DELETE SET NULL,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- -----------------------------------------------------------------------------
-- 5. REAL-TIME APP LOCK CONFIG & SMART ACCESS KEYS (5-11 Chars)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.app_lock_config (
  id TEXT PRIMARY KEY DEFAULT 'global',
  lock_mode TEXT NOT NULL DEFAULT 'NONE' CHECK (lock_mode IN ('NONE', 'ALL', 'NEW_ONLY', 'OLD_ONLY')),
  announcement TEXT NOT NULL DEFAULT 'NEET UG 2027 Rank Booster Active!',
  whatsapp_admin_number TEXT NOT NULL DEFAULT '',
  whatsapp_channel_url TEXT NOT NULL DEFAULT 'https://whatsapp.com/channel/',
  updated_by UUID REFERENCES public.students(id) ON DELETE SET NULL,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO public.app_lock_config (id, lock_mode)
VALUES ('global', 'NONE')
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS public.app_access_keys (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  access_key TEXT NOT NULL UNIQUE CHECK (char_length(access_key) BETWEEN 5 AND 11),
  key_type TEXT NOT NULL DEFAULT 'UNLIMITED' CHECK (key_type IN ('UNLIMITED', 'LIMITED_USE')),
  uses_remaining INTEGER DEFAULT NULL CHECK (uses_remaining IS NULL OR uses_remaining >= 0),
  expires_at TIMESTAMPTZ DEFAULT NULL,
  created_by UUID REFERENCES public.students(id) ON DELETE SET NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Atomic Access Key Redemption (deletes/exhausts LIMITED_USE keys immediately on use)
CREATE OR REPLACE FUNCTION public.redeem_access_key(p_key TEXT)
RETURNS boolean
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_row public.app_access_keys%ROWTYPE;
BEGIN
  SELECT * INTO v_row
  FROM public.app_access_keys
  WHERE UPPER(access_key) = UPPER(TRIM(p_key))
    AND (expires_at IS NULL OR expires_at > NOW())
  FOR UPDATE;

  IF NOT FOUND THEN
    RETURN false;
  END IF;

  IF v_row.key_type = 'LIMITED_USE' THEN
    IF COALESCE(v_row.uses_remaining, 1) <= 1 THEN
      DELETE FROM public.app_access_keys WHERE id = v_row.id;
    ELSE
      UPDATE public.app_access_keys
      SET uses_remaining = uses_remaining - 1
      WHERE id = v_row.id;
    END IF;
  END IF;

  RETURN true;
END;
$$;

-- -----------------------------------------------------------------------------
-- 6. EMERGENCY TICKETS ("Forgot Both Codes -> Emergency Box")
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.emergency_tickets (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  student_id UUID NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
  full_name TEXT NOT NULL,
  username TEXT NOT NULL,
  mobile TEXT NOT NULL DEFAULT 'Not Provided',
  streak_days INTEGER NOT NULL DEFAULT 0,
  shield_tier TEXT NOT NULL DEFAULT 'BRONZE',
  security_code_snapshot TEXT NOT NULL DEFAULT '',
  secret_code_snapshot TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_emergency_created ON public.emergency_tickets(created_at DESC);

-- -----------------------------------------------------------------------------
-- 7. QUIZ ACTIVITY LOGS (Strictly Auto-Pruned to 31 Days via Trigger)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.quiz_activity_logs (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  student_id UUID NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
  username TEXT NOT NULL,
  group_id UUID REFERENCES public.study_squads(id) ON DELETE SET NULL,
  group_name TEXT NOT NULL DEFAULT '',
  shield_tier TEXT NOT NULL DEFAULT 'BRONZE',
  correct_count INTEGER NOT NULL DEFAULT 0 CHECK (correct_count BETWEEN 0 AND 300),
  wrong_count INTEGER NOT NULL DEFAULT 0 CHECK (wrong_count BETWEEN 0 AND 300),
  score_delta INTEGER NOT NULL DEFAULT 0 CHECK (score_delta BETWEEN -300 AND 1200),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_quiz_logs_window ON public.quiz_activity_logs(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_quiz_logs_student_window ON public.quiz_activity_logs(student_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_quiz_logs_group_window ON public.quiz_activity_logs(group_id, created_at DESC);

-- Auto-Prune Trigger: Guarantees table only retains last 31 days (so custom 30d queries stay tiny & fast)
CREATE OR REPLACE FUNCTION public.prune_old_quiz_activity_logs()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
  DELETE FROM public.quiz_activity_logs
  WHERE created_at < NOW() - INTERVAL '31 days';
  RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_prune_quiz_logs ON public.quiz_activity_logs;
CREATE TRIGGER trg_prune_quiz_logs
AFTER INSERT ON public.quiz_activity_logs
FOR EACH STATEMENT
EXECUTE FUNCTION public.prune_old_quiz_activity_logs();

-- -----------------------------------------------------------------------------
-- 8. COMMUNITY MESSAGES (Strictly Capped at Latest 100 Messages via Trigger)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.community_messages (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  student_id UUID NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
  username TEXT NOT NULL,
  shield_tier TEXT NOT NULL DEFAULT 'BRONZE',
  body TEXT NOT NULL CHECK (char_length(body) BETWEEN 1 AND 2000),
  ai_generated BOOLEAN NOT NULL DEFAULT false,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_community_created ON public.community_messages(created_at DESC);

CREATE OR REPLACE FUNCTION public.cap_community_messages_100()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
  DELETE FROM public.community_messages
  WHERE id IN (
    SELECT id FROM public.community_messages
    ORDER BY created_at DESC
    OFFSET 100
  );
  RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_cap_community_messages ON public.community_messages;
CREATE TRIGGER trg_cap_community_messages
AFTER INSERT ON public.community_messages
FOR EACH STATEMENT
EXECUTE FUNCTION public.cap_community_messages_100();

-- -----------------------------------------------------------------------------
-- 9. SECRET ROOMS & SECRET MESSAGES (Capped at 150/Room + Self-Destruct)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.secret_rooms (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  room_code TEXT NOT NULL UNIQUE CHECK (char_length(room_code) BETWEEN 4 AND 24),
  title TEXT NOT NULL CHECK (char_length(title) BETWEEN 2 AND 80),
  creator_id UUID NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
  member_ids UUID[] NOT NULL DEFAULT ARRAY[]::UUID[],
  room_mode TEXT NOT NULL DEFAULT 'SECRET_CHAT' CHECK (room_mode IN ('SECRET_CHAT', 'POMODORO_POD')),
  typing_user_id UUID DEFAULT NULL,
  pomodoro_ends_at TIMESTAMPTZ DEFAULT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.secret_messages (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  room_id UUID NOT NULL REFERENCES public.secret_rooms(id) ON DELETE CASCADE,
  sender_id UUID NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
  sender_name TEXT NOT NULL,
  body TEXT NOT NULL CHECK (char_length(body) BETWEEN 1 AND 2000),
  reply_to_id UUID REFERENCES public.secret_messages(id) ON DELETE SET NULL,
  reply_preview TEXT NOT NULL DEFAULT '',
  command_tag TEXT NOT NULL DEFAULT '',
  media_id TEXT DEFAULT NULL,
  media_type TEXT DEFAULT NULL CHECK (media_type IS NULL OR media_type IN ('PHOTO', 'VOICE', 'VIDEO')),
  media_expires_at TIMESTAMPTZ DEFAULT NULL,
  delivered_to UUID[] NOT NULL DEFAULT ARRAY[]::UUID[],
  seen_by UUID[] NOT NULL DEFAULT ARRAY[]::UUID[],
  ttl_seconds INTEGER NOT NULL DEFAULT 90 CHECK (ttl_seconds BETWEEN 10 AND 86400),
  self_destruct_at TIMESTAMPTZ NOT NULL DEFAULT (NOW() + INTERVAL '90 seconds'),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_secret_msgs_room_created ON public.secret_messages(room_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_secret_msgs_destruct ON public.secret_messages(self_destruct_at);

-- Strict DB Trigger: Caps each room to latest 150 messages AND purges expired self-destruct rows
CREATE OR REPLACE FUNCTION public.cap_secret_messages_150()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
  DELETE FROM public.secret_messages
  WHERE self_destruct_at <= NOW();

  DELETE FROM public.secret_messages
  WHERE room_id = NEW.room_id
    AND id IN (
      SELECT id FROM public.secret_messages
      WHERE room_id = NEW.room_id
      ORDER BY created_at DESC
      OFFSET 150
    );
  RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_cap_secret_messages ON public.secret_messages;
CREATE TRIGGER trg_cap_secret_messages
AFTER INSERT ON public.secret_messages
FOR EACH ROW
EXECUTE FUNCTION public.cap_secret_messages_150();

-- -----------------------------------------------------------------------------
-- 10. QUESTION REPORTS (7 Specific Reasons + Deduplication) & SUGGESTIONS
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.question_reports (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  student_id UUID NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
  username TEXT NOT NULL,
  question_id TEXT NOT NULL,
  module_id TEXT NOT NULL DEFAULT 'default',
  question_preview TEXT NOT NULL,
  reason TEXT NOT NULL CHECK (reason IN (
    'Wrong Answer',
    'Typo / Formula / LaTeX Error',
    'Out of NCERT / Out of Syllabus',
    'Unclear / Missing Diagram',
    'Ambiguous / Multiple Correct Options',
    'Wrong NCERT Page / Line Reference',
    'Better Shortcut / Bounty Tip'
  )),
  note TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED')),
  bounty_awarded BOOLEAN NOT NULL DEFAULT false,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  resolved_at TIMESTAMPTZ DEFAULT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_open_report_per_user_question
  ON public.question_reports(question_id, student_id)
  WHERE status = 'OPEN';

CREATE TABLE IF NOT EXISTS public.suggestions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  student_id UUID NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
  username TEXT NOT NULL,
  title TEXT NOT NULL CHECK (char_length(title) BETWEEN 2 AND 120),
  details TEXT NOT NULL CHECK (char_length(details) BETWEEN 2 AND 1000),
  status TEXT NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'REVIEWED', 'DONE')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- -----------------------------------------------------------------------------
-- 11. 1v1 LIVE DUEL MATCHES
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.duel_matches (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  host_id UUID NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
  host_name TEXT NOT NULL,
  guest_id UUID REFERENCES public.students(id) ON DELETE SET NULL,
  guest_name TEXT DEFAULT NULL,
  topic TEXT NOT NULL DEFAULT 'Full NEET Mix',
  status TEXT NOT NULL DEFAULT 'WAITING' CHECK (status IN ('WAITING', 'ACTIVE', 'FINISHED')),
  host_score INTEGER NOT NULL DEFAULT 0,
  guest_score INTEGER NOT NULL DEFAULT 0,
  winner_id UUID DEFAULT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- -----------------------------------------------------------------------------
-- 12. ZERO-TRUST ROW-LEVEL SECURITY (RLS) POLICIES
-- -----------------------------------------------------------------------------
ALTER TABLE public.study_squads ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.students ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.admin_permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.app_lock_config ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.app_access_keys ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.emergency_tickets ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.quiz_activity_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.community_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.secret_rooms ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.secret_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.question_reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.suggestions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.duel_matches ENABLE ROW LEVEL SECURITY;

-- Students (owner or admin only — protects mobile, security_code & secret_code)
CREATE POLICY students_select_self_or_admin ON public.students
  FOR SELECT USING (auth.uid() = id OR public.is_dinu_admin());
CREATE POLICY students_insert_self ON public.students
  FOR INSERT WITH CHECK (auth.uid() = id);
CREATE POLICY students_update_self_or_admin ON public.students
  FOR UPDATE USING (auth.uid() = id OR public.is_dinu_admin());

-- Squads
CREATE POLICY squads_read_auth ON public.study_squads
  FOR SELECT USING (auth.role() = 'authenticated');
CREATE POLICY squads_write_auth ON public.study_squads
  FOR ALL USING (auth.role() = 'authenticated');

-- Admin Permissions
CREATE POLICY admin_perms_read ON public.admin_permissions
  FOR SELECT USING (auth.uid() = student_id OR public.is_dinu_admin());
CREATE POLICY admin_perms_manage ON public.admin_permissions
  FOR ALL USING (public.is_dinu_admin());

-- App Lock & Keys
CREATE POLICY lock_config_read ON public.app_lock_config
  FOR SELECT USING (auth.role() = 'authenticated');
CREATE POLICY lock_config_admin_write ON public.app_lock_config
  FOR ALL USING (public.is_dinu_admin());
CREATE POLICY access_keys_admin_all ON public.app_access_keys
  FOR ALL USING (public.is_dinu_admin());

-- Emergency Tickets (student creates own, admin reads & deletes after resolving)
CREATE POLICY emergency_insert_own ON public.emergency_tickets
  FOR INSERT WITH CHECK (auth.uid() = student_id);
CREATE POLICY emergency_select_own_or_admin ON public.emergency_tickets
  FOR SELECT USING (auth.uid() = student_id OR public.is_dinu_admin());
CREATE POLICY emergency_delete_admin ON public.emergency_tickets
  FOR DELETE USING (public.is_dinu_admin());

-- Quiz Activity Logs (authenticated read for Solo/Squad 30d leaderboards, owner insert)
CREATE POLICY quiz_logs_read ON public.quiz_activity_logs
  FOR SELECT USING (auth.role() = 'authenticated');
CREATE POLICY quiz_logs_insert_own ON public.quiz_activity_logs
  FOR INSERT WITH CHECK (auth.uid() = student_id);

-- Community Messages
CREATE POLICY community_read ON public.community_messages
  FOR SELECT USING (auth.role() = 'authenticated');
CREATE POLICY community_insert_own ON public.community_messages
  FOR INSERT WITH CHECK (auth.uid() = student_id);
CREATE POLICY community_delete_own_or_admin ON public.community_messages
  FOR DELETE USING (auth.uid() = student_id OR public.is_dinu_admin());

-- Secret Rooms & Messages (restricted strictly to room members)
CREATE POLICY secret_rooms_member_or_pod ON public.secret_rooms
  FOR SELECT USING (auth.uid() = ANY(member_ids) OR room_mode = 'POMODORO_POD');
CREATE POLICY secret_rooms_create ON public.secret_rooms
  FOR INSERT WITH CHECK (auth.uid() = creator_id AND auth.uid() = ANY(member_ids));
CREATE POLICY secret_rooms_update_member ON public.secret_rooms
  FOR UPDATE USING (auth.uid() = ANY(member_ids) OR room_mode = 'POMODORO_POD');

CREATE POLICY secret_msgs_member_read ON public.secret_messages
  FOR SELECT USING (
    EXISTS (
      SELECT 1 FROM public.secret_rooms r
      WHERE r.id = room_id AND auth.uid() = ANY(r.member_ids)
    )
  );
CREATE POLICY secret_msgs_member_insert ON public.secret_messages
  FOR INSERT WITH CHECK (
    auth.uid() = sender_id AND
    EXISTS (
      SELECT 1 FROM public.secret_rooms r
      WHERE r.id = room_id AND auth.uid() = ANY(r.member_ids)
    )
  );
CREATE POLICY secret_msgs_member_delete ON public.secret_messages
  FOR DELETE USING (
    auth.uid() = sender_id OR
    EXISTS (
      SELECT 1 FROM public.secret_rooms r
      WHERE r.id = room_id AND auth.uid() = ANY(r.member_ids)
    ) OR public.is_dinu_admin()
  );

-- Reports & Suggestions
CREATE POLICY reports_insert_own ON public.question_reports
  FOR INSERT WITH CHECK (auth.uid() = student_id);
CREATE POLICY reports_select_own_or_admin ON public.question_reports
  FOR SELECT USING (auth.uid() = student_id OR public.is_dinu_admin());
CREATE POLICY reports_admin_update_delete ON public.question_reports
  FOR ALL USING (public.is_dinu_admin());

CREATE POLICY suggestions_insert_own ON public.suggestions
  FOR INSERT WITH CHECK (auth.uid() = student_id);
CREATE POLICY suggestions_select_own_or_admin ON public.suggestions
  FOR SELECT USING (auth.uid() = student_id OR public.is_dinu_admin());
CREATE POLICY suggestions_admin_manage ON public.suggestions
  FOR ALL USING (public.is_dinu_admin());

-- 1v1 Duels
CREATE POLICY duels_read ON public.duel_matches
  FOR SELECT USING (auth.role() = 'authenticated');
CREATE POLICY duels_write ON public.duel_matches
  FOR ALL USING (auth.uid() = host_id OR auth.uid() = guest_id OR status = 'WAITING');

-- -----------------------------------------------------------------------------
-- 13. RUNTIME AI & BACKEND CONFIG, LAB SIMULATORS, 3D MODELS & MODULES
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.app_runtime_config (
  id TEXT PRIMARY KEY DEFAULT 'global',
  gemini_api_key TEXT NOT NULL DEFAULT '',
  gemini_model TEXT NOT NULL DEFAULT 'gemini-2.5-flash',
  ai_capability TEXT NOT NULL DEFAULT 'MEDIUM',
  cloudflare_worker_url TEXT NOT NULL DEFAULT 'https://dinuv2.finu352.workers.dev',
  updated_by TEXT NOT NULL DEFAULT 'admin',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.app_runtime_config ADD COLUMN IF NOT EXISTS gemini_model TEXT NOT NULL DEFAULT 'gemini-2.5-flash';
ALTER TABLE public.app_runtime_config ADD COLUMN IF NOT EXISTS ai_capability TEXT NOT NULL DEFAULT 'MEDIUM';

INSERT INTO public.app_runtime_config (id, gemini_model, ai_capability, cloudflare_worker_url)
VALUES ('global', 'gemini-2.5-flash', 'MEDIUM', 'https://dinuv2.finu352.workers.dev')
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS public.header_tap_config (
  id TEXT PRIMARY KEY DEFAULT 'global',
  config_json TEXT NOT NULL DEFAULT '{}',
  updated_by TEXT NOT NULL DEFAULT 'admin',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.published_quiz_modules (
  module_id TEXT PRIMARY KEY,
  title TEXT NOT NULL,
  subject TEXT NOT NULL DEFAULT 'ALL',
  chapter TEXT NOT NULL DEFAULT 'All Chapters',
  version_number BIGINT NOT NULL DEFAULT 1,
  question_count BIGINT NOT NULL DEFAULT 0,
  questions_json TEXT NOT NULL DEFAULT '[]',
  published_by TEXT NOT NULL DEFAULT 'admin',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.sub_admins (
  sub_admin_id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  handle_or_email TEXT NOT NULL DEFAULT '',
  access_key TEXT NOT NULL,
  resolve_reports BOOLEAN NOT NULL DEFAULT true,
  publish_content BOOLEAN NOT NULL DEFAULT true,
  edit_user_codes BOOLEAN NOT NULL DEFAULT false,
  manage_app_lock BOOLEAN NOT NULL DEFAULT false,
  manage_emergency_box BOOLEAN NOT NULL DEFAULT false,
  manage_squads BOOLEAN NOT NULL DEFAULT true,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.lab_simulators (
  id TEXT PRIMARY KEY,
  title TEXT NOT NULL,
  subject TEXT NOT NULL DEFAULT 'Physics',
  chapter TEXT NOT NULL DEFAULT 'General',
  description_hindi TEXT NOT NULL DEFAULT '',
  formula_tag TEXT NOT NULL DEFAULT '',
  ncert_ref TEXT NOT NULL DEFAULT '',
  source_type TEXT NOT NULL DEFAULT 'AI_PROMPT_SIM',
  interactive_html TEXT NOT NULL,
  controls_summary TEXT NOT NULL DEFAULT '',
  is_published BOOLEAN NOT NULL DEFAULT true,
  created_by TEXT NOT NULL DEFAULT 'admin',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.three_d_models (
  id TEXT PRIMARY KEY,
  folder_id TEXT NOT NULL DEFAULT 'f_chem_bond_vsepr',
  subject_name TEXT NOT NULL DEFAULT 'Chemistry',
  chapter_name TEXT NOT NULL DEFAULT 'Chemical Bonding',
  topic_name TEXT NOT NULL DEFAULT '3D Model',
  title TEXT NOT NULL,
  description_hindi TEXT NOT NULL DEFAULT '',
  ncert_ref TEXT NOT NULL DEFAULT '',
  source_type TEXT NOT NULL DEFAULT 'AI_GENERATED',
  preset_key TEXT NOT NULL DEFAULT '',
  code_or_url TEXT NOT NULL DEFAULT '',
  hotspot_labels_json TEXT NOT NULL DEFAULT '[]',
  is_public BOOLEAN NOT NULL DEFAULT true,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.app_runtime_config ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.header_tap_config ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.published_quiz_modules ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.sub_admins ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.lab_simulators ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.three_d_models ENABLE ROW LEVEL SECURITY;

CREATE POLICY runtime_config_read ON public.app_runtime_config FOR SELECT USING (true);
CREATE POLICY runtime_config_write ON public.app_runtime_config FOR ALL USING (public.is_dinu_admin());

CREATE POLICY header_tap_read ON public.header_tap_config FOR SELECT USING (true);
CREATE POLICY header_tap_write ON public.header_tap_config FOR ALL USING (public.is_dinu_admin());

CREATE POLICY pub_modules_read ON public.published_quiz_modules FOR SELECT USING (true);
CREATE POLICY pub_modules_write ON public.published_quiz_modules FOR ALL USING (public.is_dinu_admin());

CREATE POLICY sub_admins_admin_only ON public.sub_admins FOR ALL USING (public.is_dinu_admin());

CREATE POLICY lab_sims_read ON public.lab_simulators FOR SELECT USING (is_published = true OR public.is_dinu_admin());
CREATE POLICY lab_sims_write ON public.lab_simulators FOR ALL USING (public.is_dinu_admin());

CREATE POLICY three_d_read ON public.three_d_models FOR SELECT USING (is_public = true OR public.is_dinu_admin());
CREATE POLICY three_d_write ON public.three_d_models FOR ALL USING (public.is_dinu_admin());

-- -----------------------------------------------------------------------------
-- 14. SUPABASE REALTIME PUBLICATIONS
-- -----------------------------------------------------------------------------
ALTER PUBLICATION supabase_realtime ADD TABLE
  public.community_messages,
  public.secret_messages,
  public.secret_rooms,
  public.app_lock_config,
  public.app_runtime_config,
  public.lab_simulators,
  public.three_d_models,
  public.duel_matches,
  public.emergency_tickets;

-- =============================================================================
-- 14. V2 UPGRADE EXTENSIONS: 3-TABLE CRM, AUDIT LEDGER, AI HUB, FEATURE FLAGS
-- =============================================================================

ALTER TABLE public.students
  ADD COLUMN IF NOT EXISTS active_device_count INTEGER NOT NULL DEFAULT 1,
  ADD COLUMN IF NOT EXISTS primary_device_label TEXT NOT NULL DEFAULT 'Android Primary',
  ADD COLUMN IF NOT EXISTS session_version INTEGER NOT NULL DEFAULT 1,
  ADD COLUMN IF NOT EXISTS moderation_mode TEXT NOT NULL DEFAULT 'ACTIVE',
  ADD COLUMN IF NOT EXISTS mute_until_ms BIGINT NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS registered_source TEXT NOT NULL DEFAULT 'students';

ALTER TABLE public.app_lock_config
  ADD COLUMN IF NOT EXISTS scheduled_lock_enabled BOOLEAN NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS lock_start_ms BIGINT NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS lock_end_ms BIGINT NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS lock_headline TEXT NOT NULL DEFAULT 'DINU NEET 2027 • Access Lock',
  ADD COLUMN IF NOT EXISTS lock_message TEXT NOT NULL DEFAULT 'Admin has activated Smart Access Key lock.',
  ADD COLUMN IF NOT EXISTS config_version BIGINT NOT NULL DEFAULT 1;

ALTER TABLE public.community_messages
  ADD COLUMN IF NOT EXISTS client_message_id TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS reply_to_id TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS reply_to_username TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS reply_to_preview TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS is_pinned BOOLEAN NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS media_type TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS media_id TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS media_size_mb DOUBLE PRECISION NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS media_purge_at_ms BIGINT NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS self_destruct_at_ms BIGINT NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS liked_by_uids TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[],
  ADD COLUMN IF NOT EXISTS reported_by_uids TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[];

ALTER TABLE public.secret_rooms
  ADD COLUMN IF NOT EXISTS typing_updated_at_ms BIGINT NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS partner_online BOOLEAN NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS partner_last_seen_ms BIGINT NOT NULL DEFAULT 0;

ALTER TABLE public.secret_messages
  ADD COLUMN IF NOT EXISTS client_message_id TEXT NOT NULL DEFAULT '';

CREATE TABLE IF NOT EXISTS public.student_registry (
  user_id TEXT PRIMARY KEY,
  full_name TEXT NOT NULL DEFAULT 'NEET Aspirant',
  username TEXT NOT NULL DEFAULT 'aspirant',
  mobile TEXT NOT NULL DEFAULT '',
  security_code TEXT NOT NULL DEFAULT '4829',
  secret_code TEXT NOT NULL DEFAULT 'NEET27',
  registered_source TEXT NOT NULL DEFAULT 'student_registry',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.app_registered_users (
  user_id TEXT PRIMARY KEY,
  full_name TEXT NOT NULL DEFAULT 'NEET Aspirant',
  username TEXT NOT NULL DEFAULT 'aspirant',
  mobile TEXT NOT NULL DEFAULT '',
  security_code TEXT NOT NULL DEFAULT '4829',
  secret_code TEXT NOT NULL DEFAULT 'NEET27',
  streak_days INTEGER NOT NULL DEFAULT 1,
  total_points BIGINT NOT NULL DEFAULT 0,
  active_device_count INTEGER NOT NULL DEFAULT 1,
  primary_device_label TEXT NOT NULL DEFAULT 'Android Primary',
  session_version INTEGER NOT NULL DEFAULT 1,
  moderation_mode TEXT NOT NULL DEFAULT 'ACTIVE',
  mute_until_ms BIGINT NOT NULL DEFAULT 0,
  last_seen_at_ms BIGINT NOT NULL DEFAULT 0,
  registered_at_ms BIGINT NOT NULL DEFAULT 0,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.feature_flags_config (
  id TEXT PRIMARY KEY DEFAULT 'global',
  floating_dinu_ai_enabled BOOLEAN NOT NULL DEFAULT true,
  community_chat_enabled BOOLEAN NOT NULL DEFAULT true,
  community_min_credits INTEGER NOT NULL DEFAULT 35,
  secret_chat_enabled BOOLEAN NOT NULL DEFAULT true,
  three_d_labs_enabled BOOLEAN NOT NULL DEFAULT true,
  arena_enabled BOOLEAN NOT NULL DEFAULT true,
  exam_lockdown_enabled BOOLEAN NOT NULL DEFAULT false,
  emergency_read_only_vault_mode BOOLEAN NOT NULL DEFAULT false,
  banner_show BOOLEAN NOT NULL DEFAULT false,
  banner_text TEXT NOT NULL DEFAULT '',
  banner_priority TEXT NOT NULL DEFAULT 'INFO',
  config_version BIGINT NOT NULL DEFAULT 1,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO public.feature_flags_config (id) VALUES ('global') ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS public.ai_runtime_config (
  id TEXT PRIMARY KEY DEFAULT 'global',
  gemini_api_key TEXT NOT NULL DEFAULT '',
  primary_model TEXT NOT NULL DEFAULT 'gemini-2.5-flash',
  fallback_model TEXT NOT NULL DEFAULT 'gemini-2.5-flash-lite',
  relay_via_worker BOOLEAN NOT NULL DEFAULT true,
  temperature DOUBLE PRECISION NOT NULL DEFAULT 0.35,
  updated_by TEXT NOT NULL DEFAULT 'Admin',
  updated_at_ms BIGINT NOT NULL DEFAULT 0
);

INSERT INTO public.ai_runtime_config (id) VALUES ('global') ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS public.admin_audit_logs (
  id TEXT PRIMARY KEY,
  admin_label TEXT NOT NULL DEFAULT 'Admin',
  action TEXT NOT NULL,
  target_user_id TEXT NOT NULL DEFAULT '',
  target_label TEXT NOT NULL DEFAULT '',
  details TEXT NOT NULL DEFAULT '',
  created_at_ms BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS public.published_quiz_modules (
  id TEXT PRIMARY KEY,
  module_id TEXT NOT NULL,
  title TEXT NOT NULL,
  subject TEXT NOT NULL DEFAULT 'ALL',
  chapter TEXT NOT NULL DEFAULT 'All 119 Chapters',
  version_number BIGINT NOT NULL DEFAULT 1,
  question_count BIGINT NOT NULL DEFAULT 0,
  questions_json TEXT NOT NULL DEFAULT '[]',
  published_by TEXT NOT NULL DEFAULT 'Admin',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.sub_admins (
  id TEXT PRIMARY KEY,
  sub_admin_id TEXT NOT NULL,
  name TEXT NOT NULL,
  handle_or_email TEXT NOT NULL DEFAULT '',
  access_key TEXT NOT NULL,
  resolve_reports BOOLEAN NOT NULL DEFAULT true,
  publish_content BOOLEAN NOT NULL DEFAULT true,
  edit_user_codes BOOLEAN NOT NULL DEFAULT false,
  manage_app_lock BOOLEAN NOT NULL DEFAULT false,
  manage_emergency_box BOOLEAN NOT NULL DEFAULT false,
  manage_squads BOOLEAN NOT NULL DEFAULT true,
  created_by TEXT NOT NULL DEFAULT 'Master Admin',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.community_settings (
  id TEXT PRIMARY KEY DEFAULT 'global',
  is_locked BOOLEAN NOT NULL DEFAULT false,
  global_self_destruct_enabled BOOLEAN NOT NULL DEFAULT false,
  global_self_destruct_seconds INTEGER NOT NULL DEFAULT 30,
  slow_mode_seconds INTEGER NOT NULL DEFAULT 0,
  blocked_community_uids TEXT[] NOT NULL DEFAULT ARRAY[]::TEXT[],
  updated_by TEXT NOT NULL DEFAULT 'Admin',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO public.community_settings (id) VALUES ('global') ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS public.header_tap_config (
  id TEXT PRIMARY KEY DEFAULT 'global',
  config_json TEXT NOT NULL DEFAULT '{}',
  updated_by TEXT NOT NULL DEFAULT 'Admin',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

