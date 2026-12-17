"""服务端排行榜的 SQLite 持久化。

数据库固定位于 server/data/rank.db（按本文件所在目录确定），
表 ranks 一行对应一条上传的成绩；submission_id 唯一，用于同一局重复提交的幂等处理。
"""

from __future__ import annotations

import sqlite3
from pathlib import Path

_BASE_DIR = Path(__file__).resolve().parent
_DATA_DIR = _BASE_DIR / "data"
_DB_PATH = _DATA_DIR / "rank.db"

_SCHEMA = """
CREATE TABLE IF NOT EXISTS ranks (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    submission_id TEXT NOT NULL UNIQUE,
    username TEXT NOT NULL,
    score INTEGER NOT NULL,
    difficulty TEXT NOT NULL,
    mode TEXT NOT NULL,
    time TEXT NOT NULL
)
"""


def _connect() -> sqlite3.Connection:
    """每次操作新建自己的连接。"""
    conn = sqlite3.connect(_DB_PATH)
    conn.row_factory = sqlite3.Row
    return conn


def initialize() -> None:
    """创建目录、数据库与表。"""
    _DATA_DIR.mkdir(parents=True, exist_ok=True)
    conn = _connect()
    try:
        with conn:
            conn.execute(_SCHEMA)
    finally:
        conn.close()


def insert_rank(record: dict) -> tuple[dict, bool]:
    """按 submissionId 保存，返回（记录, 是否首次创建）。

    同一 submissionId 再次提交时不新增行，返回原记录且 created 为 False。
    """
    submission_id = record["submissionId"]
    conn = _connect()
    try:
        with conn:  # 事务：插入与查询一起提交
            cursor = conn.execute(
                "INSERT OR IGNORE INTO ranks "
                "(submission_id, username, score, difficulty, mode, time) "
                "VALUES (?, ?, ?, ?, ?, ?)",
                (
                    submission_id,
                    record["username"],
                    record["score"],
                    record["difficulty"],
                    record["mode"],
                    record["time"],
                ),
            )
            created = cursor.rowcount == 1
            row = conn.execute(
                "SELECT id, username, score, difficulty, mode, time "
                "FROM ranks WHERE submission_id = ?",
                (submission_id,),
            ).fetchone()
    finally:
        conn.close()
    return _to_record(row), created


def query_ranks(difficulty: str, mode: str) -> list[dict]:
    """返回指定分组的前 20 条记录（分数降序、id 升序）。"""
    conn = _connect()
    try:
        rows = conn.execute(
            "SELECT id, username, score, difficulty, mode, time "
            "FROM ranks "
            "WHERE difficulty = ? AND mode = ? "
            "ORDER BY score DESC, id ASC "
            "LIMIT 20",
            (difficulty, mode),
        ).fetchall()
    finally:
        conn.close()
    return [_to_record(row) for row in rows]


def _to_record(row: sqlite3.Row) -> dict:
    """数据库行 → 对外的记录对象（不包含 submissionId）。"""
    return {
        "id": row["id"],
        "username": row["username"],
        "score": row["score"],
        "difficulty": row["difficulty"],
        "mode": row["mode"],
        "time": row["time"],
    }
