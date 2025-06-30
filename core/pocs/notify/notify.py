from sshtunnel import SSHTunnelForwarder
import psycopg2
import time

# Open SSH tunnel
tunnel = SSHTunnelForwarder(
    ('experis.flows.ninja', 22),
    ssh_username='themes',
    ssh_password='Admin1234!',
    remote_bind_address=('localhost', 5432),
    local_bind_address=('localhost', 5432)
)
tunnel.start()
    
# Connect to DB
conn = psycopg2.connect(
    port=tunnel.local_bind_port,
    host="localhost",
    user="postgres",
    password="postgres",
    database="niledb"
)

# Enable NOTIFY and LISTEN
psycopg2.extensions.register_type(psycopg2.extensions.UNICODE)
conn.set_isolation_level(psycopg2.extensions.ISOLATION_LEVEL_AUTOCOMMIT)

# Listen to 'canal'
cur = conn.cursor()
cur.execute("LISTEN email")

# Infinite loop
while conn.poll() == psycopg2.extensions.POLL_OK:

    # Wait for notification
    while conn.notifies:
        notify = conn.notifies.pop(0)
        print(f"Mensaje recibido en el canal {notify.channel}: {notify.payload}")

    # Wait X seconds
    time.sleep(5)

# Close connection and tunnel
cur.close()
conn.close()
tunnel.close()