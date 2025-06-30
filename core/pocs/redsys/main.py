# #############################################
# Imports
# #############################################

from Crypto.Cipher import DES3
from flask import Flask, request
import json
import base64
import hmac
import hashlib


# #############################################
# Constants
# #############################################

MERCHANT_CURRENCY        = '978'       # Euro
MERCHANT_MERCHANTCODE    = '348032921' # Test
MERCHANT_TERMINAL        = '002'       # Terminal 1
MERCHANT_TRANSACTION_PAY = '0'         # Pago
MERCHANT_KEY             = 'sq7HjrUOBfKmC576ILgskD5srU870gJ7'

MERCHANT_MERCHANTURL     = 'http://app.alejandrandre.com/notificacion'
MERCHANT_URLKO           = 'http://app.alejandroandre.com/ko'
MERCHANT_URLOK           = 'http://app.alejandroandre.com/ok'

data = {
 'DS_MERCHANT_CURRENCY': MERCHANT_CURRENCY,
 'DS_MERCHANT_MERCHANTCODE': MERCHANT_MERCHANTCODE,
 'DS_MERCHANT_MERCHANTURL': MERCHANT_MERCHANTURL,
 'DS_MERCHANT_TERMINAL': MERCHANT_TERMINAL,
 'DS_MERCHANT_TRANSACTIONTYPE': MERCHANT_TRANSACTION_PAY,
}


# #####################################
# URLs
# #####################################

# Payment Ok
def ok(order):

    print('recibido OK ' + order, flush=True)
    values = request.values
    print(values.to_dict())
    return 'ok'

# Payment fail
def ko(order):

    print('recibido KO ' + order, flush=True)
    values = request.values
    print(values.to_dict())
    return 'ko'

# Notification
def notification():

    print('recibido Notificacion', flush=True)
    values = request.values
    print(values.to_dict())
    return 'notificacion'

# Hi
def hi():

    print('recibido HI', flush=True)
    values = request.values
    print(values.to_dict())
    return '¡hola!'


# #####################################
# Utils
# #####################################

# 3DES cypher
def encrypt_DES3(order: str) -> bytes:

    secret_key: bytes = MERCHANT_KEY.encode('utf-8')
    key = base64.b64decode(secret_key)
    cipher = DES3.new(key, DES3.MODE_CBC, IV=b'\0\0\0\0\0\0\0\0')
    return cipher.encrypt(order.encode('utf-8').ljust(16, b'\0'))


def calc_signature(order, params):

    # Diversify key
    secret_key: bytes = MERCHANT_KEY.encode('utf-8')
    cipher = DES3.new(base64.b64decode(secret_key), DES3.MODE_CBC, IV=b'\0\0\0\0\0\0\0\0')
    key = cipher.encrypt(order.encode('utf-8').ljust(16, b'\0'))

    # Signature
    signature = base64.b64encode(hmac.new(key, params, hashlib.sha256).digest())
    return signature


# #####################################
# Form
# #####################################

def form():

    return '''
    <html>
    <form name="pay" action="/pay" method="POST">
    <input type="text" name="amount" value="100.00"/>
    <input type="text" name="order" value="0000AAAA0001"/>
    <input type="submit">
    </form>
    </html>
    '''


# #####################################
# Payment
# #####################################

def pay():

    # Data
    amount = float(request.form.get("amount"))
    order = request.form.get("order")

    # Transaction data
    data['DS_MERCHANT_ORDER']  = str(order)
    data['DS_MERCHANT_AMOUNT'] = str(amount * 100)
    data['DS_MERCHANT_URLOK']  = MERCHANT_URLOK + str(order)
    data['DS_MERCHANT_URLKO']  = MERCHANT_URLKO + str(order)

    # Merchant parameters
    text = json.dumps(data).replace(' ', '').replace('\n', '')
    params = base64.b64encode(text.encode('utf-8'))
    print(params.decode('utf-8'))

    # Signature
    signature = calc_signature(order, params)
    print(signature.decode('utf-8'))

    return '''
    <html>
    <form name="from" action="https://sis-t.redsys.es:25443/sis/realizarPago" method="POST">
    <input type="hidden" name="Ds_SignatureVersion" value="HMAC_SHA256_V1"/>
    <input type="hidden" name="Ds_MerchantParameters" value="{}"/>
    <input type="hidden" name="Ds_Signature" value="{}"/>
    <input type="submit">
    </form>
    </html>
    '''.format(params.decode('utf-8'), signature.decode('utf-8'))


# #####################################
# Flask app
# #####################################

def runapp():

    app = Flask(__name__)
    app.add_url_rule('/hi', view_func=hi, methods=['GET'])
    app.add_url_rule('/notificacion', view_func=notification, methods=['GET'])
    app.add_url_rule('/ok/<string:order>', view_func=ok, methods=['GET'])
    app.add_url_rule('/ko/<string:order>', view_func=ko, methods=['GET'])
    app.add_url_rule('/form/', view_func=form, methods=['GET'])
    app.add_url_rule('/pay/', view_func=pay, methods=['POST'])
    return app


# #####################################
# Main
# #####################################

if __name__ == '__main__':

    # Run app
    #app = runapp()
    #app.run(host='0.0.0.0', port=5000, debug=True)

    response = {
        'Ds_SignatureVersion': 'HMAC_SHA256_V1', 
        'Ds_MerchantParameters': 'eyJEc19NZXJjaGFudENvZGUiOiIzNDgwMzI5MjEiLCJEc19UZXJtaW5hbCI6IjAwMiIsIkRzX09yZGVyIjoiMDAwMUFBQUEwMDA4IiwiRHNfQW1vdW50IjoiMTAwMDAiLCJEc19DdXJyZW5jeSI6Ijk3OCIsIkRzX0RhdGUiOiIxMVwvMDRcLzIwMjMiLCJEc19Ib3VyIjoiMTI6MTEiLCJEc19TZWN1cmVQYXltZW50IjoiMSIsIkRzX0NhcmRfQ291bnRyeSI6IjcyNCIsIkRzX1Jlc3BvbnNlIjoiMDAwMCIsIkRzX01lcmNoYW50RGF0YSI6IiIsIkRzX1RyYW5zYWN0aW9uVHlwZSI6IjAiLCJEc19Db25zdW1lckxhbmd1YWdlIjoiMSIsIkRzX0F1dGhvcmlzYXRpb25Db2RlIjoiMTA0MzYxIiwiRHNfQ2FyZF9CcmFuZCI6IjEiLCJEc19Qcm9jZXNzZWRQYXlNZXRob2QiOiI3OCJ9',
        'Ds_Signature': 'RwiA_wE9qCo7X4ZR4r5oBJgbfvQ6pCGoITtYQ3P476M='
    }

    # Received params
    params = response['Ds_MerchantParameters']

    # Get DS_ORDER
    result = json.loads(base64.b64decode(params).decode('utf-8'))
    print(result['Ds_Order'])

    # Calc signature
    calculated_signature = calc_signature(result['Ds_Order'], params.encode('utf-8')).decode('utf-8')
    
    # Check signature
    received_signature = response['Ds_Signature'].replace('_', '/').replace('-', '+')
    print(calculated_signature == received_signature)
