"""云排行榜 HTTP 接口（FastAPI APIRouter）。

由 A 的 server.main 统一装配，例如：

    from server import ranks
    app.include_router(ranks.router)
    app.add_event_handler("startup", ranks.startup)      # 方式一：启动事件
    # 或者 app = FastAPI(lifespan=ranks.lifespan)        # 方式二：lifespan

接口：
    POST /api/ranks                       上传一条成绩（首次 201，同一 submissionId 重传 200）
    GET  /api/ranks?difficulty=&mode=     查询该分组前 20 条（分数降序、id 升序）
"""

from __future__ import annotations

import logging
from contextlib import asynccontextmanager
from typing import Literal

from fastapi import APIRouter, Query, Response, status
from pydantic import BaseModel, Field, field_validator

from . import rank_store

logger = logging.getLogger(__name__)

router = APIRouter(tags=["ranks"])

Difficulty = Literal["easy", "normal", "hard"]
Mode = Literal["single", "battle"]


class RankSubmission(BaseModel):
    """POST /api/ranks 的请求体。"""

    submissionId: str = Field(min_length=1, max_length=128)
    username: str = Field(min_length=1, max_length=64)
    score: int = Field(ge=0)
    difficulty: Difficulty
    mode: Mode
    time: str = Field(min_length=1, max_length=64)

    @field_validator("username")
    @classmethod
    def username_not_blank(cls, value: str) -> str:
        """姓名去掉首尾空白后不能为空。"""
        value = value.strip()
        if not value:
            raise ValueError("username 不能为空")
        return value


class RankRecord(BaseModel):
    """服务端返回的成绩记录。"""

    id: int
    username: str
    score: int
    difficulty: str
    mode: str
    time: str


@asynccontextmanager
async def lifespan(app):
    """FastAPI lifespan：应用启动时初始化数据库（建目录、建表）。"""
    rank_store.initialize()
    yield


def startup() -> None:
    """启动事件回调：应用开始接受请求前初始化数据库。"""
    rank_store.initialize()


@router.post("/api/ranks", response_model=RankRecord,
             status_code=status.HTTP_201_CREATED)
def upload_rank(submission: RankSubmission, response: Response) -> dict:
    """上传一条成绩。

    首次创建返回 201 与新记录；同一 submissionId 重复提交返回 200 与原记录。
    字段非法时由 FastAPI/Pydantic 直接返回 422。
    """
    record, created = rank_store.insert_rank(submission.model_dump())
    if not created:
        response.status_code = status.HTTP_200_OK
    logger.info(
        "上传成绩 submissionId=%s difficulty=%s mode=%s score=%s -> id=%s created=%s",
        submission.submissionId, submission.difficulty, submission.mode,
        submission.score, record["id"], created,
    )
    return record


@router.get("/api/ranks", response_model=list[RankRecord])
def query_ranks(difficulty: Difficulty = Query(...),
                mode: Mode = Query("single")) -> list[dict]:
    """查询指定分组的前 20 条成绩（分数降序、id 升序），空榜返回 []。"""
    records = rank_store.query_ranks(difficulty, mode)
    logger.info(
        "查询云榜 difficulty=%s mode=%s -> %d 条",
        difficulty, mode, len(records),
    )
    return records
