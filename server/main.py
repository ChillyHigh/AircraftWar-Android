from fastapi import FastAPI
import uvicorn
from battle import router

# 直接运行本文件，监听地址和端口统一在这里设置。
HOST = "0.0.0.0"
PORT = 8080

app = FastAPI()
app.include_router(router)

if __name__ == "__main__":
    uvicorn.run(app, host=HOST, port=PORT, workers=1)
