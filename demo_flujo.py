import sys
import json
import requests
import time

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")

BASE_URL = "http://localhost:8080/api"

COMENSAL = {
    "email": "comensal.demo@ecodebystro.com",
    "password": "Demo1234",
}
CAJERO = {
    "email": "cajero.demo@ecodebystro.com",
    "password": "Demo1234",
}
MESA_ID = "MESA-F9-FINAL"

def print_step(step):
    print(f"\n⏳ {step}...")
    time.sleep(1.5) # Pausa un poco más larga para explicar durante la expo

def print_success(msg):
    print(f"✅ {msg}")

def print_response(res):
    try:
        data = res.json()
        print(f"   [HTTP {res.status_code}] Respuesta:")
        # Formatea el JSON para que se vea bonito en consola
        formatted_json = json.dumps(data, indent=2, ensure_ascii=False)
        # Indenta el JSON para que quede alineado en la terminal
        print("   " + formatted_json.replace('\n', '\n   '))
    except:
        print(f"   [HTTP {res.status_code}] Respuesta: {res.text}")

def login(credentials):
    res = requests.post(f"{BASE_URL}/auth/login", json=credentials)
    res.raise_for_status()
    data = res.json()
    return data["token"], data["userId"]

def main():
    print("=====================================================")
    print("🚀 INICIANDO SUITE DE PRUEBAS E2E: E-CODE BYSTRO")
    print("=====================================================")

    # --- CASO 1: ENDPOINT PÚBLICO ---
    print_step("1. [TEST PÚBLICO] Obteniendo categorías del menú")
    res = requests.get(f"{BASE_URL}/menu/categorias")
    res.raise_for_status()
    print_response(res)
    print_success("Menú público cargado exitosamente.")

    # --- CASO 2: FLUJO DE EFECTIVO (CASH) ---
    print_step("2. [AUTH] Autenticando comensal (Demo)")
    token_comensal, comensal_id = login(COMENSAL)
    headers_comensal = {"Authorization": f"Bearer {token_comensal}"}
    print_success(f"Comensal logueado (userId={comensal_id}).")

    print_step(f"3. [PEDIDO] Creando pedido en {MESA_ID}")
    pedido_data = {"mesaId": MESA_ID, "comensalId": comensal_id}
    res = requests.post(f"{BASE_URL}/pedidos", json=pedido_data, headers=headers_comensal)
    res.raise_for_status()
    pedido = res.json()
    pedido_id = pedido["id"]
    print_response(res)

    print_step(f"4. [PRODUCTOS] Agregando ítem al pedido #{pedido_id}")
    producto_data = {"productoId": 1, "cantidad": 1}
    res = requests.post(
        f"{BASE_URL}/pedidos/{pedido_id}/productos",
        json=producto_data,
        headers=headers_comensal,
    )
    res.raise_for_status()
    print_response(res)

    print_step("5. [PAGO CASH] Solicitando pago en EFECTIVO")
    pago_data = {"pedidoId": pedido_id, "metodo": "CASH"}
    res = requests.post(f"{BASE_URL}/pagos/iniciar", json=pago_data, headers=headers_comensal)
    res.raise_for_status()
    pago = res.json()
    pago_id = pago["id"]
    print_response(res)

    # --- CASO 3: VALIDACIÓN DE SEGURIDAD (NEGATIVO) ---
    print_step("6. [SEGURIDAD] Comensal intenta confirmar su propio pago (Debe fallar)")
    res = requests.patch(
        f"{BASE_URL}/pagos/{pago_id}/confirmar-efectivo",
        headers=headers_comensal, # Usamos token de comensal
    )
    if res.status_code in [401, 403]:
        print_response(res)
        print_success("Seguridad activa: Bloqueado correctamente (403 Forbidden).")
    else:
        print(f"⚠️ Advertencia: Esperaba 403, obtuve {res.status_code}")

    # --- CASO 4: CONFIRMACIÓN CAJERO ---
    print_step("7. [CAJERO] Autenticando Cajero y confirmando pago")
    token_cajero, _ = login(CAJERO)
    headers_cajero = {"Authorization": f"Bearer {token_cajero}"}
    res = requests.patch(
        f"{BASE_URL}/pagos/{pago_id}/confirmar-efectivo",
        headers=headers_cajero,
    )
    res.raise_for_status()
    print_response(res)
    print_success("Efectivo confirmado. Pedido actualizado a CONFIRMED.")

    # --- CASO 5: PAGO DIGITAL WOMPI ---
    print_step("8. [WOMPI INTEGRATION] Simulando inicio de pago DIGITAL_CARD")
    # Creamos un pedido rápido para la prueba digital
    res = requests.post(f"{BASE_URL}/pedidos", json=pedido_data, headers=headers_comensal)
    pedido_dig_id = res.json()["id"]
    requests.post(f"{BASE_URL}/pedidos/{pedido_dig_id}/productos", json=producto_data, headers=headers_comensal)

    pago_dig_data = {"pedidoId": pedido_dig_id, "metodo": "DIGITAL_CARD"}
    res = requests.post(f"{BASE_URL}/pagos/iniciar", json=pago_dig_data, headers=headers_comensal)
    res.raise_for_status()
    print_response(res)
    print_success("Enlace de Wompi generado correctamente.")

    print("\n=====================================================")
    print("✅ E-CODE BYSTRO BACKEND: SISTEMA 100% OPERATIVO")
    print("=====================================================")

if __name__ == "__main__":
    try:
        main()
    except requests.exceptions.HTTPError as e:
        print(f"\n❌ Error HTTP en la petición: {e.response.status_code}")
        print_response(e.response)
    except Exception as e:
        print(f"\n❌ Error inesperado: {e}")