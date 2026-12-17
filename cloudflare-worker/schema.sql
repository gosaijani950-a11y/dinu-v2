-- DINU NEET 2027 V2 — Cloudflare D1 Schema (5 GB Edge SQL)

CREATE TABLE IF NOT EXISTS module_versions (
  module_id TEXT PRIMARY KEY,
  subject TEXT NOT NULL,            -- PHYSICS, CHEMISTRY, BOTANY, ZOOLOGY
  chapter TEXT NOT NULL,
  version_number INTEGER NOT NULL DEFAULT 1,
  question_count INTEGER NOT NULL DEFAULT 0,
  updated_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS questions (
  id TEXT PRIMARY KEY,
  module_id TEXT NOT NULL,
  subject TEXT NOT NULL,
  chapter TEXT NOT NULL,
  level INTEGER NOT NULL DEFAULT 1, -- 1=Foundation, 2=PYQ, 3=Rank Booster, 4=720/720 Trap
  stem TEXT NOT NULL,
  options_json TEXT NOT NULL,       -- JSON array of 4 options
  correct_index INTEGER NOT NULL,
  ncert_ref TEXT NOT NULL,
  explanation TEXT NOT NULL,
  shortcut_trick TEXT NOT NULL DEFAULT '',
  topper_attribution TEXT NOT NULL DEFAULT '',
  diagram_r2_key TEXT DEFAULT NULL, -- Optional compressed WebP diagram in R2
  is_trap INTEGER NOT NULL DEFAULT 0,
  version_number INTEGER NOT NULL DEFAULT 1,
  updated_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_questions_module ON questions(module_id, level);
CREATE INDEX IF NOT EXISTS idx_questions_subject_ver ON questions(subject, version_number);

-- 90-Second Ephemeral Shared Media Registry (Photo / Voice / Video in Secret Chat)
CREATE TABLE IF NOT EXISTS shared_media (
  id TEXT PRIMARY KEY,
  room_id TEXT NOT NULL,
  uploader_uid TEXT NOT NULL,
  media_type TEXT NOT NULL,         -- PHOTO, VOICE, VIDEO
  mime_type TEXT NOT NULL,
  size_bytes INTEGER NOT NULL,
  duration_seconds INTEGER NOT NULL DEFAULT 0,
  r2_key TEXT NOT NULL UNIQUE,
  created_at INTEGER NOT NULL,
  expires_at INTEGER NOT NULL       -- Strictly created_at + 90000 ms
);

CREATE INDEX IF NOT EXISTS idx_shared_media_expires ON shared_media(expires_at);
CREATE INDEX IF NOT EXISTS idx_shared_media_room_user ON shared_media(room_id, uploader_uid, media_type);

-- Deduplicated Question Reports & Bounty Hunt System
CREATE TABLE IF NOT EXISTS question_reports (
  id TEXT PRIMARY KEY,
  question_id TEXT NOT NULL,
  module_id TEXT NOT NULL,
  reporter_uid TEXT NOT NULL,
  reporter_username TEXT NOT NULL,
  reason TEXT NOT NULL,
  note TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'OPEN', -- OPEN, RESOLVED, REJECTED
  bounty_awarded INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL,
  resolved_at INTEGER DEFAULT NULL
);

CREATE INDEX IF NOT EXISTS idx_reports_status_q ON question_reports(status, question_id);
CREATE INDEX IF NOT EXISTS idx_reports_module ON question_reports(module_id, status);

-- User Bounty Ledger (Error-Bounty & Topper Shortcut Badges)
CREATE TABLE IF NOT EXISTS user_bounties (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL,
  username TEXT NOT NULL,
  question_id TEXT NOT NULL,
  module_id TEXT NOT NULL,
  badge_type TEXT NOT NULL,         -- ERROR_HUNTER, TOPPER_SHORTCUT
  xp_awarded INTEGER NOT NULL DEFAULT 25,
  shortcut_text TEXT NOT NULL DEFAULT '',
  awarded_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_bounties_user ON user_bounties(user_id);

-- Live App Lock, Feature Kill-Switches, Banner & AI Runtime Edge Config
CREATE TABLE IF NOT EXISTS live_config (
  id TEXT PRIMARY KEY,
  config_json TEXT NOT NULL,
  version INTEGER NOT NULL DEFAULT 1,
  updated_at INTEGER NOT NULL
);

-- Edge Smart Access Keys Mirror (5-11 Chars with atomic burn support)
CREATE TABLE IF NOT EXISTS access_keys (
  id TEXT PRIMARY KEY,
  access_key TEXT NOT NULL UNIQUE,
  key_type TEXT NOT NULL DEFAULT 'UNLIMITED',
  uses_remaining INTEGER NOT NULL DEFAULT 1,
  max_uses INTEGER NOT NULL DEFAULT 1,
  expires_at INTEGER NOT NULL DEFAULT 0,
  created_by TEXT NOT NULL DEFAULT 'Admin',
  is_revoked INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL
);

-- Edge Admin Audit Ledger
CREATE TABLE IF NOT EXISTS admin_audit_logs (
  id TEXT PRIMARY KEY,
  admin_label TEXT NOT NULL,
  action TEXT NOT NULL,
  target_user_id TEXT NOT NULL DEFAULT '',
  target_label TEXT NOT NULL DEFAULT '',
  details TEXT NOT NULL DEFAULT '',
  created_at INTEGER NOT NULL
);

-- Edge Student CRM Mirror
CREATE TABLE IF NOT EXISTS crm_students (
  user_id TEXT PRIMARY KEY,
  payload_json TEXT NOT NULL,
  updated_at INTEGER NOT NULL
);

