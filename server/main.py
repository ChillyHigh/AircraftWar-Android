from fastapi import FastAPI
import uvicorn
from battle import router as battle_router
from ranks import router as ranks_router, lifespan

# 直接运行本文件，监听地址和端口统一在这里设置。
HOST = "0.0.0.0"
PORT = 8080

# 启动时初始化排行榜数据库，同一端口提供对战和云榜。
app = FastAPI(lifespan=lifespan)
app.include_router(battle_router)
app.include_router(ranks_router)

if __name__ == "__main__":
    uvicorn.run(app, host=HOST, port=PORT, workers=1)
