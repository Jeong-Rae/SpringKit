"""Send only aggregate counts from completed Guidebook evaluations."""
from collections import Counter
from email.message import EmailMessage
import fcntl
import hashlib
import os
from pathlib import Path
import re
import smtplib
import sqlite3
import ssl
import sys


def settings():
    host, sender, password, recipient = (
        os.environ["GUIDEBOOK_SMTP_" + key] for key in ("HOST", "FROM", "PASSWORD", "TO")
    )
    for address in (sender, recipient):
        if not re.fullmatch(r"[A-Za-z0-9._+%-]+@[A-Za-z0-9.-]+", address):
            raise ValueError("address")
    if not host or not password:
        raise ValueError("credentials")
    return host, sender, password, recipient


def send(config, digest, summary):
    host, sender, password, recipient = config
    message = EmailMessage()
    message["From"] = sender
    message["To"] = recipient
    message["Subject"] = "Guidebook 평가 요약"
    message["Message-ID"] = f"<{digest}@{sender.split('@')[1]}>"
    message.set_content(summary)
    with smtplib.SMTP_SSL(host, 465, timeout=30, context=ssl.create_default_context()) as smtp:
        smtp.login(sender, password)
        smtp.send_message(message)


def deliver(db, config, transport=send):
    # Retry the same batch before including any newly completed jobs.
    rows = db.execute("""
        SELECT job_id, snapshot_id, json_extract(result,'$.relevance'),
               json_extract(result,'$.violation'), o.attempts
        FROM guide_outbox o JOIN guide_evaluation USING(job_id)
        WHERE o.sent_at IS NULL
        ORDER BY o.attempts DESC, job_id LIMIT 100
    """).fetchall()
    if not rows:
        return 0
    batch = [row for row in rows if row[4] == rows[0][4]]
    ids = [(row[0],) for row in batch]
    digest = hashlib.sha256(str([row[:2] for row in batch]).encode()).hexdigest()
    relevance = Counter(row[2] for row in batch)
    violation = Counter(row[3] for row in batch)
    summary = (f"평가 {len(batch)}건 중 관련(TP) {relevance['TP']}건, "
               f"오탐(FP) {relevance['FP']}건, 판정 불가 {relevance['UNKNOWN']}건입니다.\n"
               f"위반 {violation['YES']}건, 준수 {violation['NO']}건, "
               f"위반 판정 불가 {violation['UNKNOWN']}건, 적용 제외 {violation['NOT_APPLICABLE']}건입니다.")
    with db:
        db.executemany("UPDATE guide_outbox SET attempts=attempts+1 WHERE job_id=?", ids)
    try:
        transport(config, digest, summary)
    except Exception as exc:
        with db:
            db.executemany("UPDATE guide_outbox SET error=? WHERE job_id=?",
                           [(type(exc).__name__, job) for job, in ids])
        raise
    with db:
        db.executemany("UPDATE guide_outbox SET sent_at=CURRENT_TIMESTAMP,error=NULL WHERE job_id=?", ids)
    return len(ids)


def main():
    if os.getenv("GUIDEBOOK_EVALUATOR") == "1":
        return
    config = settings()
    directory = Path.home() / ".adaptive-guidebook"
    path = directory / "adaptive-guidebook.db"
    info = directory.lstat()
    if (path.resolve() != path or not path.is_file() or info.st_uid != os.getuid()
            or info.st_mode & 0o777 != 0o700):
        raise PermissionError("database")
    with (directory / "snapshot-mail.lock").open("a") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        db = sqlite3.connect(path, timeout=1, isolation_level="IMMEDIATE")
        try:
            count = deliver(db, config)
            print(f"sent={count}")
        finally:
            db.close()


if __name__ == "__main__":
    try:
        main()
    except KeyError:
        sys.exit("운영 메일 설정에 필요한 GUIDEBOOK_SMTP 환경 변수를 확인하세요.")
    except Exception as error:
        sys.exit("snapshot mail: " + type(error).__name__)
