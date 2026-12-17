"""同难度双人配对，房间内串行广播比分与结算。"""
import asyncio
import logging
import uuid
from collections import defaultdict
from fastapi import APIRouter, WebSocket, WebSocketDisconnect

router = APIRouter()
waiting = defaultdict(list)
queue_lock = asyncio.Lock()
log = logging.getLogger("uvicorn.error")

class Room:
    def __init__(self, players):
        self.id = uuid.uuid4().hex
        self.players = players
        self.scores = {"1": 0, "2": 0}
        self.dead = {"1": False, "2": False}
        self.finished = False
        self.lock = asyncio.Lock()

    async def broadcast(self, message):
        for player in self.players:
            await player["socket"].send_json(message)

@router.websocket("/battle")
async def battle(socket: WebSocket):
    await socket.accept()
    player = {"socket": socket, "room": None, "number": None}
    difficulty = None
    try:
        join = await socket.receive_json()
        if join.get("type") != "JOIN" or join.get("difficulty") not in ("easy", "normal", "hard"):
            await socket.close(code=1008)
            return
        difficulty = join["difficulty"]
        async with queue_lock:
            if waiting[difficulty]:
                opponent = waiting[difficulty].pop(0)
                room = Room([opponent, player])
                for number, member in enumerate(room.players, 1):
                    member["room"] = room
                    member["number"] = str(number)
                async with room.lock:
                    for member in room.players:
                        await member["socket"].send_json({"type": "START", "roomId": room.id,
                                                         "playerId": int(member["number"])})
                log.info("START %s %s", room.id, difficulty)
            else:
                waiting[difficulty].append(player)
                await socket.send_json({"type": "WAITING"})
        while True:
            message = await socket.receive_json()
            room = player["room"]
            if room is None:
                continue
            async with room.lock:
                number = player["number"]
                if room.finished or room.dead[number]:
                    continue
                kind = message.get("type")
                if kind not in ("SCORE", "DEAD"):
                    continue
                score = message.get("score")
                if type(score) is not int or score < 0:
                    await socket.close(code=1008)
                    break
                room.scores[number] = score
                if kind == "DEAD":
                    room.dead[number] = True
                if all(room.dead.values()):
                    room.finished = True
                    winner = 0 if room.scores["1"] == room.scores["2"] else (1 if room.scores["1"] > room.scores["2"] else 2)
                    await room.broadcast({"type": "RESULT", "scores": room.scores, "winner": winner})
                    log.info("RESULT %s %s", room.id, room.scores)
                else:
                    await room.broadcast({"type": "STATE", "scores": room.scores, "dead": room.dead})
    except (WebSocketDisconnect, OSError, RuntimeError, ValueError):
        log.info("Disconnected %s", difficulty)
    finally:
        async with queue_lock:
            if player in waiting[difficulty]:
                waiting[difficulty].remove(player)
        room = player["room"]
        if room is not None:
            async with room.lock:
                if not room.finished:
                    room.finished = True
                    for opponent in room.players:
                        if opponent is not player:
                            try:
                                await opponent["socket"].send_json({"type": "INTERRUPTED", "reason": "对手连接已断开"})
                            except (WebSocketDisconnect, OSError, RuntimeError):
                                pass
