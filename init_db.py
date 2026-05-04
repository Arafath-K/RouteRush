import os
import psycopg2
from dotenv import load_dotenv

load_dotenv()

DATABASE_URL = os.environ.get("DATABASE_URL")

if not DATABASE_URL:
    print("Error: DATABASE_URL not found in environment.")
    exit(1)

def init_db():
    try:
        conn = psycopg2.connect(DATABASE_URL)
        cur = conn.cursor()
        
        with open("supabase_setup.sql", "r") as f:
            sql = f.read()
            
        cur.execute(sql)
        conn.commit()
        cur.close()
        conn.close()
        print("Database initialized successfully from supabase_setup.sql!")
    except Exception as e:
        print(f"Failed to initialize database: {e}")

if __name__ == "__main__":
    init_db()
