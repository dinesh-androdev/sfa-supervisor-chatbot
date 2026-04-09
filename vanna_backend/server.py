"""
server.py — FastAPI REST server for the SFA Sales Intelligence Chatbot.

Endpoint:  POST /api/chat
Request:   { "session_id": "<uuid>", "message": "<natural language question>" }
Response:  { "answer": "...", "generated_sql": "...", "session_id": "..." }

Start with:
    uvicorn server:app --host 0.0.0.0 --port 8000
"""

import os
import time
import logging
from contextlib import asynccontextmanager
from datetime import date
from typing import Optional

import anthropic
from dotenv import load_dotenv
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel

load_dotenv()

logging.basicConfig(level=logging.INFO)
log = logging.getLogger("sfa-chat")

# ── Session store ──────────────────────────────────────────────────────────────
# { session_id: { "history": [...], "last_access": float } }
_sessions: dict = {}
SESSION_TTL = 30 * 60  # 30 minutes

MAX_HISTORY = 10  # max turns kept per session


def get_session(session_id: str) -> list:
    now = time.time()
    # Expire old sessions
    for sid in list(_sessions.keys()):
        if now - _sessions[sid]["last_access"] > SESSION_TTL:
            del _sessions[sid]
    if session_id not in _sessions:
        _sessions[session_id] = {"history": [], "last_access": now}
    else:
        _sessions[session_id]["last_access"] = now
    return _sessions[session_id]["history"]


def append_session(session_id: str, role: str, content: str):
    history = get_session(session_id)
    history.append({"role": role, "content": content})
    if len(history) > MAX_HISTORY * 2:
        _sessions[session_id]["history"] = history[-(MAX_HISTORY * 2):]


# ── Vanna + Anthropic clients ──────────────────────────────────────────────────
vn = None
claude = None


@asynccontextmanager
async def lifespan(app: FastAPI):
    global vn, claude
    log.info("Initialising Vanna AI and Anthropic client...")
    from vanna_client import get_vanna
    vn = get_vanna()
    claude = anthropic.Anthropic(api_key=os.environ["ANTHROPIC_API_KEY"])
    log.info("Ready.")
    yield


app = FastAPI(title="SFA Sales Intelligence API", lifespan=lifespan)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


# ── Request / Response models ──────────────────────────────────────────────────

class ChatRequest(BaseModel):
    session_id: str
    message: str


class ChatResponse(BaseModel):
    answer: str
    generated_sql: Optional[str] = None
    session_id: str


# ── Helpers ────────────────────────────────────────────────────────────────────

SYSTEM_PROMPT = """You are a Sales Intelligence assistant for a Sales Force Automation (SFA) system.
You help Sales Managers understand salesman performance, route activity, outlet health, and product sales.

You have been given SQL query results from the company's database. Use them to give a clear,
specific, 2-4 sentence answer. Use names, numbers, and dates from the data.
Do NOT include SQL, JSON, or technical jargon in your answer.

Today's date is {today}.
"""


def format_answer(
    message: str,
    sql: Optional[str],
    df_result,
    history: list,
) -> str:
    """
    Use Claude to format the SQL result + conversation history into a natural answer.
    """
    today = date.today().isoformat()

    # Build the user content
    if df_result is not None and not df_result.empty:
        result_text = df_result.to_string(index=False, max_rows=20)
    else:
        result_text = "(No data returned)"

    user_content = f"Question: {message}\n\nSQL result:\n{result_text}"
    if sql:
        user_content += f"\n\nGenerated SQL:\n{sql}"

    # Build messages: prior history + this turn
    messages = []
    for turn in history[:-1]:  # exclude the current user message (added below)
        messages.append({"role": turn["role"], "content": turn["content"]})
    messages.append({"role": "user", "content": user_content})

    response = claude.messages.create(
        model="claude-sonnet-4-6",
        max_tokens=400,
        system=SYSTEM_PROMPT.format(today=today),
        messages=messages,
    )
    return response.content[0].text.strip()


# ── Endpoint ───────────────────────────────────────────────────────────────────

@app.post("/api/chat", response_model=ChatResponse)
async def chat(req: ChatRequest):
    if not req.message.strip():
        raise HTTPException(status_code=400, detail="message cannot be empty")

    history = get_session(req.session_id)
    append_session(req.session_id, "user", req.message)

    generated_sql: Optional[str] = None
    df_result = None

    try:
        # Vanna: natural language → SQL → execute
        sql = vn.generate_sql(question=req.message)
        generated_sql = sql
        log.info("Generated SQL: %s", sql)

        df_result = vn.run_sql(sql=sql)
        log.info("SQL returned %d rows", len(df_result) if df_result is not None else 0)

    except Exception as exc:
        log.warning("Vanna SQL generation/execution failed: %s", exc)
        # Fall through — Claude will answer from conversation context alone

    try:
        answer = format_answer(req.message, generated_sql, df_result, history)
    except Exception as exc:
        log.error("Claude formatting failed: %s", exc)
        answer = "I'm sorry, I couldn't process your request right now. Please try again."

    append_session(req.session_id, "assistant", answer)

    return ChatResponse(
        answer=answer,
        generated_sql=generated_sql,
        session_id=req.session_id,
    )


@app.get("/health")
async def health():
    return {"status": "ok"}
