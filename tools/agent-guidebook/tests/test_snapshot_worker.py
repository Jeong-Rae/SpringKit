import hashlib
import json
import os
from pathlib import Path
import sqlite3
import tempfile
import unittest
from unittest.mock import Mock, patch

import snapshot_worker as worker


def verdict(relevance="TP", violation="NO"):
    return dict(relevance=relevance, violation=violation, structure="branch",
                reason="executable if", candidate="check syntax")


class EvaluationTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.folder = Path(temp.name).resolve()
        self.db = sqlite3.connect(self.folder / "data")
        self.addCleanup(self.db.close)
        self.db.execute("PRAGMA foreign_keys=ON")
        self.db.execute("CREATE TABLE guide_snapshot(snapshot_id TEXT PRIMARY KEY, payload TEXT)")
        self.key = hashlib.sha256(b"{}").hexdigest()
        self.db.execute("INSERT INTO guide_snapshot VALUES (?, '{}')", (self.key,))
        worker.initialize(self.db)
        self.allow(True)

    def allow(self, yes):
        file = self.folder / "snapshot-approval.json"
        file.write_text(json.dumps(dict(cases=[dict(id=self.key)], transmit=[self.key] if yes else [])))
        file.chmod(0o600)

    def queue(self, model="model-a", run="initial"):
        worker.enqueue(self.db, self.folder, model, run, None)

    def run_jobs(self, agent):
        return worker.drain(self.db, self.folder, 5, agent)

    def test_retry_preserves_history_and_outbox(self):
        self.queue()
        self.queue()
        agent = Mock(side_effect=[TimeoutError(), verdict(), verdict("FP","NOT_APPLICABLE"),
                                 verdict("UNKNOWN","UNKNOWN")])
        self.assertEqual(self.run_jobs(agent), (0, 1))
        self.db.close()
        self.db = sqlite3.connect(self.folder / "data")
        self.addCleanup(self.db.close)
        self.assertEqual(self.run_jobs(agent), (1, 0))
        self.queue()
        self.assertEqual(self.run_jobs(agent), (0, 0))
        self.queue(run="round-2")
        self.queue(model="model-b")
        self.assertEqual(self.run_jobs(agent), (2, 0))
        rows = self.db.execute("""SELECT model,attempts,json_extract(result,'$.relevance')
            FROM guide_evaluation ORDER BY job_id""").fetchall()
        self.assertEqual(rows, [("model-a",2,"TP"), ("model-a",1,"FP"), ("model-b",1,"UNKNOWN")])
        self.assertEqual(self.db.execute("SELECT count(*) FROM guide_outbox").fetchone()[0],3)

    def test_revocation_and_tamper_prevent_dispatch(self):
        self.queue()
        agent = Mock()
        self.allow(False)
        self.assertEqual(self.run_jobs(agent), (0, 0))
        self.allow(True)
        self.db.execute("UPDATE guide_snapshot SET payload='unexpected'")
        with self.assertRaises(ValueError):
            self.run_jobs(agent)
        agent.assert_not_called()

    def test_reassessment_only_runs_requested_version(self):
        self.queue()
        self.queue(run="second")
        agent = Mock(return_value=verdict())
        worker.drain(self.db, self.folder, 10, agent, selection=("model-a","second"))
        self.assertEqual(agent.call_count,1)
        self.assertEqual(self.db.execute(
            "SELECT run_key FROM guide_evaluation WHERE result IS NULL").fetchall(), [("initial",)])

    def test_recursive_worker_exits_before_opening_database(self):
        with patch.dict(os.environ, GUIDEBOOK_EVALUATOR="1"), patch("sqlite3.connect") as connect:
            self.assertEqual(worker.main(),0)
            connect.assert_not_called()

    def test_malformed_results_are_not_sent(self):
        for decision in [verdict("FP","YES"), verdict("UNKNOWN","NO"), {}, {"other":"fake"}]:
            with self.assertRaises(ValueError):
                worker.validate(decision)

    def test_evaluator_sandbox(self):
        def fake(command, **options):
            self.assertIn("read-only", command)
            self.assertIn("--ephemeral", command)
            self.assertEqual(options["env"]["GUIDEBOOK_EVALUATOR"], "1")
            self.assertNotIn("SMTP_PASSWORD", options["env"])
            self.assertNotIn("sensitive input", str(command))
            self.assertIn(b"sensitive input", options["input"])
            Path(command[command.index("-o")+1]).write_text(json.dumps(verdict()))
        with patch.dict(os.environ, SMTP_PASSWORD="private"), patch("subprocess.run", side_effect=fake):
            self.assertEqual(worker.evaluate("model-a","sensitive input"),verdict())
