"""
vanna_client.py — Shared Vanna AI instance factory.
Both train_vanna.py and server.py import get_vanna() from here.
"""

import os
from vanna.anthropic.anthropic_chat import AnthropicChat
from vanna.chromadb.chromadb_vector import ChromaDB_VectorStore


class SalesVanna(ChromaDB_VectorStore, AnthropicChat):
    def __init__(self, config=None):
        ChromaDB_VectorStore.__init__(self, config=config)
        AnthropicChat.__init__(self, config=config)


def get_vanna() -> SalesVanna:
    """Return a configured and connected Vanna instance."""
    vn = SalesVanna(config={
        "api_key": os.environ["ANTHROPIC_API_KEY"],
        "model":   "claude-sonnet-4-6",
    })

    vn.connect_to_mysql(
        host=os.getenv("MYSQL_HOST",     "localhost"),
        dbname=os.getenv("MYSQL_DATABASE", "sfa_sales"),
        user=os.getenv("MYSQL_USER",     "root"),
        password=os.getenv("MYSQL_PASSWORD", ""),
        port=int(os.getenv("MYSQL_PORT", "3306")),
    )
    return vn
