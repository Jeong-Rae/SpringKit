import json
import os
from pathlib import Path
import sqlite3
import tempfile
import unittest
from unittest.mock import Mock, patch

import snapshot_mail as mail
import snapshot_worker as worker


class MailTest(unittest.TestCase):
    def test_retry_after_restart_does_not_reassess_or_mix_batches(self):
        with tempfile.TemporaryDirectory() as tmp:
            file = Path(tmp) / "data"
            db = sqlite3.connect(file)
            worker.initialize(db)

            def add(key):
                with db:
                    db.execute("""INSERT INTO guide_evaluation
                        (snapshot_id,model,policy_hash,policy,schema_json,run_key,result)
                        VALUES (?, 'model','hash','policy','{}','initial',?)""",
                               (key, json.dumps(dict(relevance="FP", violation="NOT_APPLICABLE",
                                                    reason="private source"))))
                    db.execute("INSERT INTO guide_outbox VALUES(last_insert_rowid(),0,NULL,NULL)")

            add("private-id")
            before = db.execute("SELECT * FROM guide_evaluation").fetchall()
            transport = Mock(side_effect=[TimeoutError("private password"), None, None])
            with self.assertRaises(TimeoutError):
                mail.deliver(db, (), transport)
            db.close()
            db = sqlite3.connect(file)
            self.addCleanup(db.close)
            self.assertEqual(db.execute("SELECT * FROM guide_evaluation").fetchall(), before)
            self.assertEqual(db.execute("SELECT * FROM guide_outbox").fetchone(),
                             (1, 1, "TimeoutError", None))
            add("second")
            self.assertEqual(mail.deliver(db, (), transport), 1)
            self.assertEqual(transport.call_args_list[0], transport.call_args_list[1])
            self.assertIn("오탐(FP) 1건", transport.call_args.args[2])
            self.assertNotIn("private", str(transport.call_args))
            self.assertEqual(mail.deliver(db, (), transport), 1)
            self.assertEqual(mail.deliver(db, (), transport), 0)
            self.assertEqual(transport.call_count, 3)
            self.assertEqual(db.execute("SELECT attempts FROM guide_outbox WHERE sent_at IS NOT NULL "
                                        "AND error IS NULL ORDER BY job_id").fetchall(), [(2,), (1,)])
            self.assertEqual(db.execute("SELECT * FROM guide_evaluation WHERE job_id=1").fetchall(), before)

    def test_operational_email_is_opt_in(self):
        with patch.dict(os.environ, {}, clear=True), patch("smtplib.SMTP_SSL") as smtp:
            with self.assertRaises(KeyError):
                mail.main()
            smtp.assert_not_called()

    def test_one_recipient_over_tls(self):
        with patch("smtplib.SMTP_SSL") as smtp:
            mail.send(("host", "from@example.org", "private", "to@example.org"), "hash", "summary")
            client = smtp.return_value.__enter__.return_value
            message = client.send_message.call_args.args[0]
            self.assertEqual(message["To"], "to@example.org")
            self.assertNotIn("private", str(message))
            self.assertEqual(message.get_content().strip(), "summary")
