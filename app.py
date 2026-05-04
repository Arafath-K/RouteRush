"""
RouteRush — Premium Bus Ticket Booking Platform
=================================================
Backend Application (Flask)

JUSTIFICATION FOR SERVLETS (Flask Routes):
------------------------------------------
Flask routes serve the same purpose as Java Servlets — they handle HTTP
requests and produce HTTP responses.  Each route below acts as a dedicated
"servlet" responsible for a single concern:

  • LoginServlet   (/login)          – Authenticates users via POST, creates
                                       server-side sessions.
  • RegisterServlet(/register)       – Validates & persists new user accounts.
  • BookingServlet (/booking, /api/search) – Serves the search UI and
                                       returns matching buses via AJAX/JSON.
  • SeatServlet   (/seats, /api/seats)   – Renders the interactive seat map
                                       and reports real-time availability.
  • DetailsServlet(/details)         – Collects passenger information and
                                       writes it to the database.
  • PaymentServlet(/payment, /api/payment) – Simulates secure payment
                                       processing and updates booking status.
  • TicketServlet (/ticket)          – Generates the e-ticket view and
                                       provides a downloadable version.

JUSTIFICATION FOR JSON / AJAX:
-------------------------------
  • JSON is the data-interchange format between the browser and the server.
    Bus search results, seat availability maps, and payment confirmations are
    all transferred as lightweight JSON objects — far more efficient than
    full-page reloads.
  • AJAX (Asynchronous JavaScript and XML — now predominantly JSON) allows
    the seat-selection page to check availability WITHOUT refreshing, the
    search page to display results dynamically, and the payment page to
    process transactions in the background, giving users real-time feedback.
"""

from flask import (
    Flask, render_template, request, redirect, url_for,
    session, jsonify, flash, make_response
)
from werkzeug.security import generate_password_hash, check_password_hash
import psycopg2
from psycopg2.extras import RealDictCursor
from dotenv import load_dotenv
import json
import os
import uuid
import random
from datetime import datetime, timedelta
from functools import wraps

# ── App Configuration ────────────────────────────────────────────────────────
load_dotenv()
app = Flask(__name__)
app.secret_key = "routerush-super-secret-key-2026"
app.config["DATABASE_URL"] = os.environ.get("DATABASE_URL")

# ── Database Helpers ─────────────────────────────────────────────────────────

def get_db():
    """Return a psycopg2 connection."""
    conn = psycopg2.connect(app.config["DATABASE_URL"])
    return conn


def query_db(query, args=(), one=False):
    """Execute a read query and return results."""
    conn = get_db()
    cur = conn.cursor(cursor_factory=RealDictCursor)
    cur.execute(query, args)
    try:
        rv = cur.fetchall()
    except psycopg2.ProgrammingError:
        rv = []
    conn.close()
    return (rv[0] if rv else None) if one else rv


def execute_db(query, args=()):
    """Execute a write query and commit."""
    conn = get_db()
    cur = conn.cursor()
    cur.execute(query, args)
    conn.commit()
    conn.close()

# ── Database Initialisation ─────────────────────────────────────────────────

# Removed init_db for Supabase migration (tables handled manually)

# ── Auth Decorator ───────────────────────────────────────────────────────────

def login_required(f):
    @wraps(f)
    def decorated(*args, **kwargs):
        if "user_id" not in session:
            flash("Please log in to continue.", "warning")
            return redirect(url_for("login"))
        return f(*args, **kwargs)
    return decorated


# ── ROUTES / "SERVLETS" ─────────────────────────────────────────────────────

# ── Landing Page ─────────────────────────────────────────────────────────────

@app.route("/")
def landing():
    """Render the landing page with 3-D bus animation & parallax effect."""
    popular_routes = [
        {"from": "Chennai", "to": "Madurai", "price": 499, "buses": 42},
        {"from": "Chennai", "to": "Coimbatore", "price": 699, "buses": 38},
        {"from": "Chennai", "to": "Bangalore", "price": 849, "buses": 55},
        {"from": "Madurai", "to": "Chennai", "price": 399, "buses": 35},
        {"from": "Chennai", "to": "Trichy", "price": 549, "buses": 28},
        {"from": "Coimbatore", "to": "Chennai", "price": 799, "buses": 32},
    ]
    cities = _get_all_cities()
    return render_template("landing.html", popular_routes=popular_routes, cities=cities)


# ── Login Servlet ────────────────────────────────────────────────────────────

@app.route("/login", methods=["GET", "POST"])
def login():
    if request.method == "POST":
        username = request.form.get("username", "").strip()
        password = request.form.get("password", "")
        user = query_db("SELECT * FROM users WHERE username = %s OR email = %s",
                        (username, username), one=True)
        if user and check_password_hash(user["password_hash"], password):
            session["user_id"] = user["id"]
            session["username"] = user["username"]
            session["full_name"] = user["full_name"] or user["username"]
            flash("Welcome back, " + session["full_name"] + "!", "success")
            return redirect(url_for("booking"))
        flash("Invalid username or password.", "danger")
    return render_template("login.html")


# ── Register Servlet ─────────────────────────────────────────────────────────

@app.route("/register", methods=["GET", "POST"])
def register():
    if request.method == "POST":
        username  = request.form.get("username", "").strip()
        email     = request.form.get("email", "").strip()
        full_name = request.form.get("full_name", "").strip()
        phone     = request.form.get("phone", "").strip()
        password  = request.form.get("password", "")
        confirm   = request.form.get("confirm_password", "")

        if password != confirm:
            flash("Passwords do not match.", "danger")
            return render_template("register.html")

        if len(password) < 6:
            flash("Password must be at least 6 characters.", "danger")
            return render_template("register.html")

        try:
            execute_db(
                """INSERT INTO users (username, email, password_hash, full_name, phone)
                   VALUES (%s, %s, %s, %s, %s)""",
                (username, email, generate_password_hash(password), full_name, phone),
            )
            flash("Account created successfully! Please log in.", "success")
            return redirect(url_for("login"))
        except psycopg2.IntegrityError:
            flash("Username or email already exists.", "danger")

    return render_template("register.html")


# ── API Auth Servlets (for Android) ──────────────────────────────────────────

@app.route("/api/login", methods=["POST"])
def api_login():
    data = request.get_json()
    username = data.get("username", "").strip()
    password = data.get("password", "")
    user = query_db("SELECT * FROM users WHERE username = %s OR email = %s",
                    (username, username), one=True)
    if user and check_password_hash(user["password_hash"], password):
        session["user_id"] = user["id"]
        session["username"] = user["username"]
        session["full_name"] = user["full_name"] or user["username"]
        return jsonify({"status": "success", "message": "Logged in", "user": {"id": user["id"], "username": user["username"], "full_name": user["full_name"]}})
    return jsonify({"status": "error", "message": "Invalid username or password"}), 401

@app.route("/api/register", methods=["POST"])
def api_register():
    data = request.get_json()
    username  = data.get("username", "").strip()
    email     = data.get("email", "").strip()
    full_name = data.get("full_name", "").strip()
    phone     = data.get("phone", "").strip()
    password  = data.get("password", "")

    if len(password) < 6:
        return jsonify({"status": "error", "message": "Password must be at least 6 characters"}), 400

    try:
        execute_db(
            """INSERT INTO users (username, email, password_hash, full_name, phone)
               VALUES (%s, %s, %s, %s, %s)""",
            (username, email, generate_password_hash(password), full_name, phone),
        )
        return jsonify({"status": "success", "message": "Account created successfully!"})
    except psycopg2.IntegrityError:
        return jsonify({"status": "error", "message": "Username or email already exists"}), 400


# ── Logout ───────────────────────────────────────────────────────────────────

@app.route("/logout")
def logout():
    session.clear()
    flash("You have been logged out.", "info")
    return redirect(url_for("landing"))


# ── Booking Servlet (search page) ───────────────────────────────────────────

@app.route("/booking")
@login_required
def booking():
    cities = _get_all_cities()
    return render_template("booking.html", cities=cities)


# ── Search API (AJAX / JSON) ────────────────────────────────────────────────

@app.route("/api/search", methods=["POST"])
def api_search():
    """Return matching buses as JSON.  Called via AJAX from the booking page."""
    data = request.get_json()
    from_city = data.get("from", "")
    to_city   = data.get("to", "")
    date      = data.get("date", "")
    bus_type  = data.get("bus_type", "all")

    query = """SELECT * FROM buses
               WHERE LOWER(from_city) = LOWER(%s)
                 AND LOWER(to_city)   = LOWER(%s)"""
    params = [from_city, to_city]

    if bus_type and bus_type != "all":
        query += " AND LOWER(bus_type) = LOWER(%s)"
        params.append(bus_type)

    query += " ORDER BY price ASC"
    buses = query_db(query, params)

    results = []
    for b in buses:
        # Count already-booked seats for the requested date
        booked = query_db(
            "SELECT COUNT(*) as cnt FROM booked_seats WHERE bus_id=%s AND travel_date=%s",
            (b["id"], date), one=True
        )
        booked_count = booked["cnt"] if booked else 0
        available = b["total_seats"] - booked_count

        results.append({
            "id":             b["id"],
            "bus_name":       b["bus_name"],
            "bus_number":     b["bus_number"],
            "bus_type":       b["bus_type"],
            "operator":       b["operator"],
            "from_city":      b["from_city"],
            "to_city":        b["to_city"],
            "departure_time": b["departure_time"],
            "arrival_time":   b["arrival_time"],
            "duration":       b["duration"],
            "price":          float(b["price"]),
            "total_seats":    b["total_seats"],
            "available_seats": available,
            "rating":         float(b["rating"]) if b["rating"] else 0.0,
            "amenities":      b["amenities"].split(",") if b["amenities"] else [],
        })

    return jsonify({"buses": results, "count": len(results)})


# ── Seat Selection Servlet ───────────────────────────────────────────────────

@app.route("/seats/<int:bus_id>")
@login_required
def seats(bus_id):
    travel_date = request.args.get("date", "")
    bus = query_db("SELECT * FROM buses WHERE id = %s", (bus_id,), one=True)
    if not bus:
        flash("Bus not found.", "danger")
        return redirect(url_for("booking"))

    session["current_bus_id"]   = bus_id
    session["current_travel_date"] = travel_date
    return render_template("seats.html", bus=bus, travel_date=travel_date)


# ── Seat Availability API (AJAX / JSON) ─────────────────────────────────────

@app.route("/api/seats/<int:bus_id>")
def api_seats(bus_id):
    """Return booked seats for a bus on a given date."""
    travel_date = request.args.get("date", "")
    booked = query_db(
        "SELECT seat_number FROM booked_seats WHERE bus_id=%s AND travel_date=%s",
        (bus_id, travel_date),
    )
    return jsonify({"booked_seats": [s["seat_number"] for s in booked]})


# ── Passenger Details Servlet ────────────────────────────────────────────────

@app.route("/details", methods=["GET", "POST"])
@login_required
def details():
    if request.method == "POST":
        data = request.get_json()
        session["selected_seats"] = data.get("seats", [])
        session["passenger_count"] = len(session["selected_seats"])
        return jsonify({"status": "ok"})

    bus_id = session.get("current_bus_id")
    bus = query_db("SELECT * FROM buses WHERE id = %s", (bus_id,), one=True)
    selected_seats = session.get("selected_seats", [])
    return render_template(
        "details.html", bus=bus,
        selected_seats=selected_seats,
        travel_date=session.get("current_travel_date", ""),
    )


# ── Payment Servlet ─────────────────────────────────────────────────────────

@app.route("/payment")
@login_required
def payment():
    bus_id = session.get("current_bus_id")
    bus = query_db("SELECT * FROM buses WHERE id = %s", (bus_id,), one=True)
    selected_seats = session.get("selected_seats", [])
    total = float(bus["price"]) * len(selected_seats) if bus else 0
    return render_template(
        "payment.html", bus=bus,
        selected_seats=selected_seats,
        total=total,
        travel_date=session.get("current_travel_date", ""),
    )


# ── Process Payment API (AJAX / JSON) ───────────────────────────────────────

@app.route("/api/payment", methods=["POST"])
@login_required
def api_payment():
    """Process payment, create booking, save passengers & booked seats."""
    data = request.get_json()
    passengers     = data.get("passengers", [])
    payment_method = data.get("payment_method", "card")

    bus_id      = session.get("current_bus_id")
    travel_date = session.get("current_travel_date")
    user_id     = session["user_id"]

    bus = query_db("SELECT * FROM buses WHERE id=%s", (bus_id,), one=True)
    if not bus:
        return jsonify({"status": "error", "message": "Bus not found"}), 400

    selected_seats = [p["seat"] for p in passengers]
    total_amount   = float(bus["price"]) * len(passengers)
    booking_id     = "RR" + uuid.uuid4().hex[:8].upper()
    transaction_id = "TXN" + uuid.uuid4().hex[:10].upper()

    conn = get_db()
    cur = conn.cursor()
    try:
        # 1. Create booking
        cur.execute(
            """INSERT INTO bookings
               (booking_id, user_id, bus_id, travel_date, total_passengers, total_amount, status)
               VALUES (%s,%s,%s,%s,%s,%s,%s)""",
            (booking_id, user_id, bus_id, travel_date, len(passengers), total_amount, "confirmed"),
        )

        # 2. Save passengers
        for p in passengers:
            cur.execute(
                "INSERT INTO passengers (booking_id, name, age, gender, seat_number) VALUES (%s,%s,%s,%s,%s)",
                (booking_id, p["name"], p["age"], p["gender"], p["seat"]),
            )

        # 3. Mark seats as booked
        for seat in selected_seats:
            cur.execute(
                "INSERT INTO booked_seats (bus_id, travel_date, seat_number, booking_id) VALUES (%s,%s,%s,%s)",
                (bus_id, travel_date, seat, booking_id),
            )

        # 4. Record payment
        cur.execute(
            """INSERT INTO payments
               (booking_id, amount, payment_method, transaction_id, status)
               VALUES (%s,%s,%s,%s,%s)""",
            (booking_id, total_amount, payment_method, transaction_id, "success"),
        )

        conn.commit()
    except Exception as e:
        conn.rollback()
        return jsonify({"status": "error", "message": str(e)}), 500
    finally:
        conn.close()

    session["last_booking_id"] = booking_id
    return jsonify({
        "status":         "success",
        "booking_id":     booking_id,
        "transaction_id": transaction_id,
        "total_amount":   total_amount,
    })


# ── Ticket Servlet ───────────────────────────────────────────────────────────

@app.route("/ticket/<booking_id>")
@login_required
def ticket(booking_id):
    booking = query_db("SELECT * FROM bookings WHERE booking_id=%s", (booking_id,), one=True)
    if not booking:
        flash("Booking not found.", "danger")
        return redirect(url_for("booking"))

    bus = query_db("SELECT * FROM buses WHERE id=%s", (booking["bus_id"],), one=True)
    passengers = query_db("SELECT * FROM passengers WHERE booking_id=%s", (booking_id,))
    payment = query_db("SELECT * FROM payments WHERE booking_id=%s", (booking_id,), one=True)

    return render_template(
        "ticket.html",
        booking=booking, bus=bus,
        passengers=passengers, payment=payment,
    )


# ── My Bookings (bonus) ─────────────────────────────────────────────────────

@app.route("/my-bookings")
@login_required
def my_bookings():
    bookings = query_db(
        """SELECT b.*, bus.bus_name, bus.from_city, bus.to_city,
                  bus.departure_time, bus.arrival_time
           FROM bookings b
           JOIN buses bus ON b.bus_id = bus.id
           WHERE b.user_id = %s
           ORDER BY b.created_at DESC""",
        (session["user_id"],),
    )
    return render_template("my_bookings.html", bookings=bookings)


# ── Admin: Database Management Panel ────────────────────────────────────────

@app.route("/admin")
@login_required
def admin():
    users = query_db("SELECT id, username, email, full_name, phone, created_at FROM users")
    buses = query_db("SELECT * FROM buses")
    bookings = query_db(
        """SELECT b.*, u.username, bus.bus_name
           FROM bookings b
           JOIN users u ON b.user_id = u.id
           JOIN buses bus ON b.bus_id = bus.id
           ORDER BY b.created_at DESC"""
    )
    payments = query_db(
        """SELECT p.*, b.booking_id as bid
           FROM payments p
           JOIN bookings b ON p.booking_id = b.booking_id
           ORDER BY p.created_at DESC"""
    )
    return render_template("admin.html", users=users, buses=buses,
                           bookings=bookings, payments=payments)


# ── Admin API — CRUD for buses ───────────────────────────────────────────────

@app.route("/api/admin/bus", methods=["POST"])
@login_required
def admin_add_bus():
    data = request.get_json()
    execute_db(
        """INSERT INTO buses
           (bus_name, bus_number, bus_type, operator, from_city, to_city,
            departure_time, arrival_time, duration, price, total_seats, rating, amenities)
           VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s)""",
        (data["bus_name"], data["bus_number"], data["bus_type"], data["operator"],
         data["from_city"], data["to_city"], data["departure_time"], data["arrival_time"],
         data["duration"], data["price"], data["total_seats"], data.get("rating", 4.0),
         data.get("amenities", "")),
    )
    return jsonify({"status": "ok"})


@app.route("/api/admin/bus/<int:bus_id>", methods=["DELETE"])
@login_required
def admin_delete_bus(bus_id):
    execute_db("DELETE FROM buses WHERE id = %s", (bus_id,))
    return jsonify({"status": "ok"})


# ── Utility ──────────────────────────────────────────────────────────────────

def _get_all_cities():
    rows = query_db("SELECT DISTINCT from_city FROM buses UNION SELECT DISTINCT to_city FROM buses")
    return sorted(set(r['from_city'] for r in rows))


# ── Startup ──────────────────────────────────────────────────────────────────

with app.app_context():
    pass

if __name__ == "__main__":
    app.run(debug=True, host="0.0.0.0", port=5000)
