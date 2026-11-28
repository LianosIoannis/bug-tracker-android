const express = require('express');
const { list, upsert, remove } = require('./db');

const app = express();
const port = Number(process.env.PORT || 3000);
const host = process.env.HOST || '127.0.0.1';
const uuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const priorities = new Set(['LOW', 'MEDIUM', 'HIGH']);
const statuses = new Set(['OPEN', 'IN_PROGRESS', 'CLOSED']);

app.use(express.json());

app.get('/issues', (_req, res) => {
  res.json(list.all());
});

app.put('/issues/:id', (req, res) => {
  const { id } = req.params;
  const { title, description, priority, status, createdAt } = req.body ?? {};
  if (
    !uuid.test(id) ||
    typeof title !== 'string' || !title.trim() || title.length > 120 ||
    typeof description !== 'string' || description.length > 4000 ||
    !priorities.has(priority) || !statuses.has(status) ||
    !Number.isSafeInteger(createdAt) || createdAt < 0
  ) {
    return res.status(400).json({ error: 'Invalid issue fields.' });
  }

  upsert.run(id, title.trim(), description, priority, status, createdAt);
  res.sendStatus(204);
});

app.delete('/issues/:id', (req, res) => {
  if (!uuid.test(req.params.id)) {
    return res.status(400).json({ error: 'Invalid issue ID.' });
  }
  remove.run(req.params.id);
  res.sendStatus(204);
});

const server = app.listen(port, host, (error) => {
  if (error) {
    console.error(`Could not start the Bug Tracker API: ${error.message}`);
    process.exitCode = 1;
    return;
  }
  console.log(`Bug Tracker API listening on http://${host}:${server.address().port}`);
});
