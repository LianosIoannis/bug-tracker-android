const { DatabaseSync } = require('node:sqlite');
const { join } = require('node:path');

const db = new DatabaseSync(process.env.BUG_TRACKER_DB || join(__dirname, 'issues.sqlite'));
db.exec(`
  CREATE TABLE IF NOT EXISTS issues (
    id TEXT PRIMARY KEY NOT NULL,
    title TEXT NOT NULL,
    description TEXT NOT NULL,
    priority TEXT NOT NULL CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    status TEXT NOT NULL CHECK (status IN ('OPEN', 'IN_PROGRESS', 'CLOSED')),
    createdAt INTEGER NOT NULL
  ) STRICT
`);

const list = db.prepare('SELECT * FROM issues ORDER BY createdAt DESC, id');
const upsert = db.prepare(`
  INSERT INTO issues (id, title, description, priority, status, createdAt)
  VALUES (?, ?, ?, ?, ?, ?)
  ON CONFLICT (id) DO UPDATE SET
    title = excluded.title,
    description = excluded.description,
    priority = excluded.priority,
    status = excluded.status
`);
const remove = db.prepare('DELETE FROM issues WHERE id = ?');

module.exports = { list, upsert, remove };
